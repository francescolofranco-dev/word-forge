package com.wordforge.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

class TipJarManager(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectMutex = Mutex()
    private val loadMutex = Mutex()

    private val _uiState = MutableStateFlow<TipJarUiState>(TipJarUiState.Loading)
    val uiState: StateFlow<TipJarUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<TipJarEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<TipJarEvent> = _events.asSharedFlow()

    private var productDetailsById: Map<String, ProductDetails> = emptyMap()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                if (list.isEmpty()) {
                    clearPurchasingState()
                    return@PurchasesUpdatedListener
                }
                scope.launch {
                    handlePurchases(list, notifyUser = true)
                    clearPurchasingState()
                }
            }
            BillingResponseCode.USER_CANCELED -> {
                clearPurchasingState()
            }
            else -> {
                clearPurchasingState()
                billingErrorMessage(billingResult.responseCode)?.let { msg ->
                    _events.tryEmit(TipJarEvent.Error(msg))
                }
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun loadProducts() {
        scope.launch {
            loadMutex.withLock {
                _uiState.value = TipJarUiState.Loading
                val connectResult = ensureConnected()
                if (connectResult.responseCode != BillingResponseCode.OK) {
                    _uiState.value = TipJarUiState.Unavailable(
                        billingErrorMessage(connectResult.responseCode)
                            ?: "Google Play Billing is unavailable right now."
                    )
                    return@withLock
                }

                // Settle any previously purchased or pending tip before presenting tiers.
                settleUnconsumedPurchases()

                val productList = TipJarCatalog.productIds.map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
                val params = QueryProductDetailsParams.newBuilder()
                    .setProductList(productList)
                    .build()

                val result = billingClient.queryProductDetails(params)
                if (result.billingResult.responseCode != BillingResponseCode.OK) {
                    _uiState.value = TipJarUiState.Unavailable(
                        billingErrorMessage(result.billingResult.responseCode)
                            ?: "Tips aren't available right now. Please try again later."
                    )
                    return@withLock
                }

                val details = result.productDetailsList.orEmpty()
                productDetailsById = details.associateBy { it.productId }

                val rawProducts = details.map { detail ->
                    RawTipProduct(
                        productId = detail.productId,
                        formattedPrice = selectPrimaryOffer(detail)?.formattedPrice,
                    )
                }
                val options = mapTipOptions(rawProducts)
                _uiState.value = if (options.isEmpty()) {
                    TipJarUiState.Unavailable("Tips aren't available right now. Please try again later.")
                } else {
                    TipJarUiState.Ready(options = options)
                }
            }
        }
    }

    fun launchTipPurchase(activity: Activity, productId: String) {
        val details = productDetailsById[productId]
        if (details == null) {
            _events.tryEmit(TipJarEvent.Error("That option isn't available right now."))
            return
        }

        _uiState.update { state ->
            if (state is TipJarUiState.Ready) state.copy(purchasingProductId = productId) else state
        }

        val productDetailsParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        selectPrimaryOffer(details)?.offerToken?.takeIf { it.isNotBlank() }?.let { token ->
            productDetailsParamsBuilder.setOfferToken(token)
        }
        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParamsBuilder.build()))
            .build()

        val result = billingClient.launchBillingFlow(activity, billingFlowParams)
        if (result.responseCode != BillingResponseCode.OK) {
            clearPurchasingState()
            if (result.responseCode != BillingResponseCode.USER_CANCELED) {
                billingErrorMessage(result.responseCode)?.let { msg ->
                    _events.tryEmit(TipJarEvent.Error(msg))
                }
            }
        }
    }

    private suspend fun ensureConnected(): BillingResult = connectMutex.withLock {
        if (billingClient.isReady) {
            return@withLock BillingResult.newBuilder()
                .setResponseCode(BillingResponseCode.OK)
                .build()
        }
        suspendCancellableCoroutine { cont ->
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (cont.isActive) cont.resume(billingResult)
                }

                override fun onBillingServiceDisconnected() {
                    // Auto-reconnection is enabled; if setup hasn't completed, wait or let next call retry.
                }
            })
        }
    }

    private suspend fun settleUnconsumedPurchases() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val result = billingClient.queryPurchasesAsync(params)
        if (result.billingResult.responseCode == BillingResponseCode.OK) {
            handlePurchases(result.purchasesList, notifyUser = false)
        }
    }

    private suspend fun handlePurchases(purchases: List<Purchase>, notifyUser: Boolean) {
        val tipIds = TipJarCatalog.productIds.toSet()
        for (purchase in purchases) {
            if (purchase.productsList.none { it.productId in tipIds }) continue
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    val consumeParams = ConsumeParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    val consumeResult = billingClient.consumePurchase(consumeParams)
                    if (consumeResult.billingResult.responseCode == BillingResponseCode.OK) {
                        if (notifyUser) _events.tryEmit(TipJarEvent.ThankYou)
                    } else if (notifyUser) {
                        val msg = billingErrorMessage(consumeResult.billingResult.responseCode)
                            ?: "Couldn't complete your tip. Please try again."
                        _events.tryEmit(TipJarEvent.Error(msg))
                    }
                }
                Purchase.PurchaseState.PENDING -> {
                    if (notifyUser) _events.tryEmit(TipJarEvent.Pending)
                }
                else -> Unit
            }
        }
    }

    private fun selectPrimaryOffer(details: ProductDetails): ProductDetails.OneTimePurchaseOfferDetails? {
        val offers = details.oneTimePurchaseOfferDetailsList
        if (!offers.isNullOrEmpty()) {
            val standardBuy = offers.firstOrNull {
                it.rentalDetails == null && it.preorderDetails == null && it.formattedPrice.isNotBlank()
            }
            return standardBuy ?: offers.firstOrNull { it.formattedPrice.isNotBlank() }
        }
        return details.oneTimePurchaseOfferDetails
    }

    private fun clearPurchasingState() {
        _uiState.update { state ->
            if (state is TipJarUiState.Ready && state.purchasingProductId != null) {
                state.copy(purchasingProductId = null)
            } else {
                state
            }
        }
    }

    fun close() {
        scope.cancel()
        billingClient.endConnection()
    }
}
