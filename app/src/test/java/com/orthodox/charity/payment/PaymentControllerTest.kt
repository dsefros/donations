package com.orthodox.charity.payment

import java.math.BigDecimal
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class PaymentControllerTest {
    private class FakeBackend : PaymentBackend {
        val calls = AtomicInteger()
        val cancels = AtomicInteger()
        val closes = AtomicInteger()
        val started = CompletableDeferred<Unit>()
        val answer = CompletableDeferred<AppPaymentResult>()
        lateinit var emit: (PaymentEvent) -> Unit
        override suspend fun pay(amount: BigDecimal, onEvent: (PaymentEvent) -> Unit): AppPaymentResult {
            calls.incrementAndGet()
            emit = onEvent
            started.complete(Unit)
            return answer.await()
        }
        override suspend fun cancelReading() { cancels.incrementAndGet() }
        override suspend fun close() { closes.incrementAndGet() }
    }

    private fun scenario(startDelayMs: Long = 0,
                         block: suspend (PaymentController, FakeBackend) -> Unit) = runBlocking {
        val backend = FakeBackend()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val controller = PaymentController(backend, scope, scope, startDelayMs = startDelayMs)
        try {
            withTimeout(5_000) { block(controller, backend) }
        } finally { scope.cancel() }
    }

    @Test fun repeatedStartAndRecreationDoNotResubmitPayment() = scenario { controller, backend ->
        repeat(5) { controller.start(BigDecimal("500")) }
        backend.started.await()
        assertEquals(1, backend.calls.get())
        backend.answer.complete(AppPaymentResult.Success)
        controller.session.first { it.phase == PaymentPhase.Approved }
        controller.start(BigDecimal("500"))
        assertEquals(1, backend.calls.get())
    }

    @Test fun processingCannotBeCancelledOrRevertedByLateReadingEvent() = scenario { controller, backend ->
        controller.start(BigDecimal("500")); backend.started.await()
        backend.emit(PaymentEvent.Reading); backend.emit(PaymentEvent.Processing)
        backend.emit(PaymentEvent.Reading)
        assertEquals(PaymentPhase.Processing, controller.session.value.phase)
        assertFalse(controller.cancel())
        assertEquals(0, backend.cancels.get())
    }

    @Test fun soundIsClaimedOnlyOnceAfterApproval() = scenario { controller, backend ->
        controller.start(BigDecimal("500")); backend.started.await()
        backend.emit(PaymentEvent.Reading); backend.emit(PaymentEvent.PinRequested)
        assertFalse(controller.claimApprovalSignal())
        backend.emit(PaymentEvent.PinRequested); backend.emit(PaymentEvent.Processing)
        assertFalse(controller.claimApprovalSignal())
        backend.answer.complete(AppPaymentResult.Success)
        controller.session.first { it.phase == PaymentPhase.Approved }
        assertTrue(controller.claimApprovalSignal())
        repeat(5) { assertFalse(controller.claimApprovalSignal()) }
    }

    @Test fun delayedResponseKeepsOperationAliveUntilActualApproval() = scenario { controller, backend ->
        controller.start(BigDecimal("500")); backend.started.await()
        backend.emit(PaymentEvent.Reading); backend.emit(PaymentEvent.Processing)
        backend.emit(PaymentEvent.ResponseDelayed)
        assertEquals(PaymentPhase.ProcessingDelayed, controller.session.value.phase)
        assertFalse(controller.cancel())
        backend.answer.complete(AppPaymentResult.Success)
        controller.session.first { it.phase == PaymentPhase.Approved }
    }

    @Test fun cancelWaitsForBackendAndLateApprovalWins() = scenario { controller, backend ->
        controller.start(BigDecimal("500")); backend.started.await()
        backend.emit(PaymentEvent.Reading)
        assertTrue(controller.cancel())
        assertEquals(PaymentPhase.Cancelling, controller.session.value.phase)
        assertFalse(controller.cancel())
        backend.answer.complete(AppPaymentResult.Success)
        controller.session.first { it.phase == PaymentPhase.Approved }
    }

    @Test fun acknowledgedReaderCancellationReturnsCancelled() = scenario { controller, backend ->
        controller.start(BigDecimal("500")); backend.started.await()
        backend.emit(PaymentEvent.Reading); controller.cancel()
        backend.answer.complete(AppPaymentResult.Declined)
        controller.session.first { it.phase == PaymentPhase.Cancelled }
        assertNull(controller.session.value.result)
    }

    @Test fun cancelledBeforeSubmissionDoesNotBecomeUnknownOutcome() = scenario { controller, backend ->
        controller.start(BigDecimal("500")); backend.started.await()
        assertTrue(controller.cancel())
        backend.answer.completeExceptionally(PaymentCancelledBeforeStartException())

        controller.session.first { it.phase == PaymentPhase.Cancelled }
        assertNull(controller.session.value.result)
    }

    @Test fun cancelDuringPreparationDoesNotCallBackend() = scenario(startDelayMs = 1_000) { controller, backend ->
        controller.start(BigDecimal("500"))
        assertTrue(controller.cancel())

        controller.session.first { it.phase == PaymentPhase.Cancelled }
        assertEquals(0, backend.calls.get())
    }

    @Test fun declinedResultIgnoresLateVendorEvents() = scenario { controller, backend ->
        controller.start(BigDecimal("500")); backend.started.await()
        backend.answer.complete(AppPaymentResult.Declined)
        controller.session.first { it.phase == PaymentPhase.Declined }
        backend.emit(PaymentEvent.PinRequested)
        assertEquals(PaymentPhase.Declined, controller.session.value.phase)
        assertFalse(controller.claimApprovalSignal())
    }

    @Test fun backendErrorAfterCardReadHasUnknownOutcome() = scenario { controller, backend ->
        controller.start(BigDecimal("500")); backend.started.await()
        backend.emit(PaymentEvent.Reading); backend.emit(PaymentEvent.Processing)
        backend.answer.completeExceptionally(IllegalStateException("Lost connection"))
        controller.session.first { it.phase == PaymentPhase.Unknown }
        assertEquals(AppPaymentResult.Unknown, controller.session.value.result)
    }

    @Test fun preparationFailureIsNotApproval() = scenario { controller, backend ->
        controller.start(BigDecimal("500")); backend.started.await()
        backend.answer.completeExceptionally(IllegalStateException("No service"))
        controller.session.first { it.phase == PaymentPhase.Failed }
    }

    @Test fun invalidAmountDoesNotStartBackend() = scenario { controller, backend ->
        controller.start(BigDecimal.ZERO)
        delay(10)
        assertEquals(0, backend.calls.get())
        assertEquals(PaymentPhase.Idle, controller.session.value.phase)
    }
}
