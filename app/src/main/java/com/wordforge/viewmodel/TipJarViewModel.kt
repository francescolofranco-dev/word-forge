package com.wordforge.viewmodel

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.wordforge.billing.TipJarEvent
import com.wordforge.billing.TipJarManager
import com.wordforge.billing.TipJarUiState
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

class TipJarViewModel(application: Application) : AndroidViewModel(application) {

    private val manager = TipJarManager(application.applicationContext)

    val uiState: StateFlow<TipJarUiState> = manager.uiState
    val events: SharedFlow<TipJarEvent> = manager.events

    fun loadProducts() {
        manager.loadProducts()
    }

    fun launchTipPurchase(activity: Activity, productId: String) {
        manager.launchTipPurchase(activity, productId)
    }

    override fun onCleared() {
        super.onCleared()
        manager.close()
    }
}
