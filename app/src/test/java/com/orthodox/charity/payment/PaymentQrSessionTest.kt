package com.orthodox.charity.payment

import org.junit.Assert.*
import org.junit.Test

class PaymentQrSessionTest {
    private val waiting = PaymentSession(PaymentPhase.WaitingForCard)
    private val link = "https://qr.nspk.ru/example"

    @Test fun callbackEnablesMixedPaymentWithoutAnotherStart() {
        val session = waiting.accept(PaymentEvent.QrReceived(link))
        assertEquals(link, session.qrLink)
        assertTrue(session.mixedReading)
        assertTrue(session.readingObserved)
        assertTrue(session.canCancel)
        assertFalse(session.cardReadConfirmed)
    }

    @Test fun repeatedMixedStateKeepsReceivedQr() {
        val session = waiting.accept(PaymentEvent.QrReceived(link))
            .accept(PaymentEvent.MixedReading)
        assertEquals(link, session.qrLink)
    }

    @Test fun mixedProcessingRestoresTapSignalAndDisablesCancellation() {
        val processing = waiting.accept(PaymentEvent.QrReceived(link))
            .accept(PaymentEvent.Processing)
        assertEquals(PaymentPhase.Processing, processing.phase)
        assertTrue(processing.cardReadConfirmed)
        assertFalse(processing.canCancel)
        assertEquals(processing, processing.accept(PaymentEvent.QrReceived("late")))
    }

    @Test fun explicitQrOnlyModeDoesNotPlayCardSignal() {
        val processing = waiting.accept(PaymentEvent.QrReceived(link))
            .accept(PaymentEvent.QrOnlyReading).accept(PaymentEvent.Processing)
        assertEquals(PaymentPhase.Processing, processing.phase)
        assertFalse(processing.cardReadConfirmed)
        assertFalse(processing.canCancel)
    }

    @Test fun pinConfirmsCardEvenWhenQrWasAvailable() {
        val session = waiting.accept(PaymentEvent.QrReceived(link))
            .accept(PaymentEvent.PinRequested)
        assertTrue(session.cardReadConfirmed)
        assertFalse(session.canCancel)
    }

    @Test fun emptyAndLateCallbacksAreIgnored() {
        assertEquals(waiting, waiting.accept(PaymentEvent.QrReceived(" ")))
        val approved = waiting.copy(phase = PaymentPhase.Approved)
        assertEquals(approved, approved.accept(PaymentEvent.QrReceived(link)))
        val cancelling = waiting.copy(phase = PaymentPhase.Cancelling, cancelRequested = true)
        assertEquals(cancelling, cancelling.accept(PaymentEvent.QrReceived(link)))
    }

    @Test fun cardOnlyStateRemovesQrAndRetainsCardSound() {
        val session = waiting.accept(PaymentEvent.QrReceived(link))
            .accept(PaymentEvent.Reading).accept(PaymentEvent.Processing)
        assertNull(session.qrLink)
        assertFalse(session.mixedReading)
        assertTrue(session.cardReadConfirmed)
    }
}
