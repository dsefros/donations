package com.orthodox.charity.payment

import org.junit.Assert.*
import org.junit.Test

class PaymentResultMessageTest {
    @Test fun providerReasonIsRetainedWhenDeclined() {
        val processing = PaymentSession(PaymentPhase.Processing)
        val declined = processing.accept(PaymentEvent.ResultMessage("Недостаточно средств"))
            .copy(phase = PaymentPhase.Declined)
        assertEquals("Недостаточно средств", declined.resultMessage)
        assertEquals(AppPaymentResult.Declined, declined.result)
        assertEquals(declined, declined.accept(PaymentEvent.ResultMessage("late")))
    }

    @Test fun blankReasonDoesNotInventInsufficientFunds() {
        assertNull(PaymentSession(PaymentPhase.Processing)
            .accept(PaymentEvent.ResultMessage(" ")).resultMessage)
    }
}
