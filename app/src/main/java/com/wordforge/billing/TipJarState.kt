package com.wordforge.billing

import com.android.billingclient.api.BillingClient.BillingResponseCode

data class TipOption(
    val productId: String,
    val title: String,
    val subtitle: String,
    val formattedPrice: String,
)

data class RawTipProduct(
    val productId: String,
    val formattedPrice: String?,
)

sealed interface TipJarUiState {
    data object Loading : TipJarUiState
    data class Ready(
        val options: List<TipOption>,
        val purchasingProductId: String? = null,
    ) : TipJarUiState

    data class Unavailable(val message: String) : TipJarUiState
}

sealed interface TipJarEvent {
    data object ThankYou : TipJarEvent
    data object Pending : TipJarEvent
    data class Error(val message: String) : TipJarEvent
}

fun mapTipOptions(rawProducts: List<RawTipProduct>): List<TipOption> =
    rawProducts
        .mapNotNull { raw ->
            val spec = TipJarCatalog.specFor(raw.productId) ?: return@mapNotNull null
            val price = raw.formattedPrice?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            spec to TipOption(
                productId = spec.productId,
                title = spec.title,
                subtitle = spec.subtitle,
                formattedPrice = price,
            )
        }
        .sortedBy { (spec, _) -> spec.sortOrder }
        .map { (_, option) -> option }

fun billingErrorMessage(responseCode: Int): String? = when (responseCode) {
    BillingResponseCode.OK,
    BillingResponseCode.USER_CANCELED -> null
    BillingResponseCode.BILLING_UNAVAILABLE ->
        "Google Play Billing is unavailable on this device."
    BillingResponseCode.SERVICE_UNAVAILABLE,
    BillingResponseCode.NETWORK_ERROR ->
        "Couldn't reach Google Play. Check your connection and try again."
    BillingResponseCode.ITEM_UNAVAILABLE ->
        "This option isn't available right now."
    else ->
        "Something went wrong with Google Play. Please try again."
}
