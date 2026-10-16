package com.orthodox.charity.payment

import org.junit.Assert.*
import org.junit.Test

class PaymentPinSessionTest {
    private val pin = PaymentSession(PaymentPhase.WaitingForCard)
        .accept(PaymentEvent.PinRequested)

    @Test fun timeoutDoesNotCompletePinEntry() {
        assertFalse(pin.pinEntryCompleted)
        assertTrue(pin.pinEntryRequested)
        assertFalse(pin.accept(PaymentEvent.ResponseDelayed).pinEntryCompleted)
        assertEquals(PaymentPhase.PinEntering, pin.accept(PaymentEvent.ResponseDelayed).phase)
    }

    @Test fun actualExchangeCompletesPinEvenAfterTimeout() {
        val session = pin.accept(PaymentEvent.ResponseDelayed)
            .accept(PaymentEvent.Processing)
        assertTrue(session.pinEntryCompleted)
        assertTrue(session.pinEntryRequested)
        assertEquals(PaymentPhase.Processing, session.phase)
    }

    @Test fun repeatedPinRequestRequiresNewCompletion() {
        val session = pin.accept(PaymentEvent.Processing)
            .accept(PaymentEvent.PinRequested)
        assertFalse(session.pinEntryCompleted)
        assertEquals(PaymentPhase.PinEntering, session.phase)
    }
}
