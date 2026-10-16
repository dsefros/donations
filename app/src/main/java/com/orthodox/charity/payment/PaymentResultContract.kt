package com.orthodox.charity.payment

internal object PaymentResultContract {
    const val EXTRA_RESULT = "app_payment_result"
    const val EXTRA_RESULT_PRESENTED = "app_payment_result_presented"
    fun encode(result: AppPaymentResult): String = when (result) {
        AppPaymentResult.Success -> "approved"
        AppPaymentResult.Declined -> "declined"
        AppPaymentResult.Error -> "error"
        AppPaymentResult.Unknown -> "unknown"
    }
    fun decode(value: String?): AppPaymentResult? = when (value) {
        "approved" -> AppPaymentResult.Success
        "declined" -> AppPaymentResult.Declined
        "error" -> AppPaymentResult.Error
        "unknown" -> AppPaymentResult.Unknown
        else -> null
    }
}
