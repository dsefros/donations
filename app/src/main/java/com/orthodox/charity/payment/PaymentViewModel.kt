package com.orthodox.charity.payment

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Retains the in-flight operation when Android recreates the Activity. */
internal class PaymentViewModel(application: Application) : AndroidViewModel(application) {
    val controller = PaymentController(SkyTechPaymentBackend(application), viewModelScope, PaymentCleanup.scope)
    override fun onCleared() { controller.dispose() }
}

internal object PaymentCleanup {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
