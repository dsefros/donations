package com.orthodox.charity.payment

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test

class PaymentSubmissionTest {
    @Test fun cancelBeforeConnectionPreventsPreparation() = runBlocking {
        val submission = PaymentSubmission()
        var connected = false
        assertTrue(submission.cancelBeforeSubmission())

        val failure = runCatching { submission.prepare { connected = true } }.exceptionOrNull()

        assertTrue(failure is PaymentCancelledBeforeStartException)
        assertFalse(connected)
        assertFalse(submission.trySubmit())
    }

    @Test fun cancelDuringConnectionStopsPreparationAndPreventsPayment() = runBlocking {
        withTimeout(5_000) {
            val submission = PaymentSubmission()
            val connecting = CompletableDeferred<Unit>()
            val connected = CompletableDeferred<Unit>()
            val cleanedUp = CompletableDeferred<Unit>()
            var submitted = false
            val payment = async {
                try {
                    submission.prepare {
                        connecting.complete(Unit)
                        try { connected.await() } finally { cleanedUp.complete(Unit) }
                    }
                    submitted = submission.trySubmit()
                } catch (_: PaymentCancelledBeforeStartException) {
                    // Expected: the SDK must never receive this operation.
                }
            }
            connecting.await()
            assertTrue(submission.cancelBeforeSubmission())
            payment.await()
            cleanedUp.await()

            assertFalse(submitted)
            assertFalse(submission.trySubmit())
        }
    }

    @Test fun cancelAfterReadinessStillPreventsSubmission() = runBlocking {
        val submission = PaymentSubmission()
        submission.prepare { Unit }

        assertTrue(submission.cancelBeforeSubmission())
        assertFalse(submission.trySubmit())
    }

    @Test fun submittedPaymentMustKeepItsActualResult() = runBlocking {
        val submission = PaymentSubmission()
        submission.prepare { Unit }
        assertTrue(submission.trySubmit())

        assertFalse(submission.cancelBeforeSubmission())
        assertFalse(submission.trySubmit())
    }

    @Test fun cancellationBetweenSubmissionAndReaderStartWaitsForActualReading() = runBlocking {
        withTimeout(5_000) {
            val submission = PaymentSubmission()
            assertTrue(submission.trySubmit())
            assertFalse(submission.cancelBeforeSubmission())
            var cancellations = 0
            val cancellation = async {
                if (submission.awaitReadingStarted()) cancellations++
            }
            yield()
            assertFalse(cancellation.isCompleted)
            assertEquals(0, cancellations)

            submission.onReadingStarted()
            cancellation.await()
            assertEquals(1, cancellations)
            submission.finish()
        }
    }

    @Test fun completedTransactionDoesNotReceiveLateCancellation() = runBlocking {
        withTimeout(5_000) {
            val submission = PaymentSubmission()
            assertTrue(submission.trySubmit())
            val cancellation = async { submission.awaitReadingStarted() }
            yield()
            submission.finish()

            assertFalse(cancellation.await())
            submission.onReadingStarted()
            assertFalse(submission.awaitReadingStarted())
        }
    }

    @Test fun stateObservedBeforeSubmissionDoesNotConfirmNewReaderStart() = runBlocking {
        withTimeout(5_000) {
            val submission = PaymentSubmission()
            submission.onReadingStarted()
            assertTrue(submission.trySubmit())
            val cancellation = async { submission.awaitReadingStarted() }
            yield()
            assertFalse(cancellation.isCompleted)
            submission.finish()
            assertFalse(cancellation.await())
        }
    }

    @Test fun finishedPaymentWinsWhenBothReaderAndResultAreAlreadyAvailable() = runBlocking {
        val submission = PaymentSubmission()
        assertTrue(submission.trySubmit())
        submission.onReadingStarted()
        submission.finish()

        assertTrue(submission.isFinished)
        assertFalse(submission.awaitReadingStarted())
    }
}
