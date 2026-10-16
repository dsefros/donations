package com.orthodox.charity.payment

import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select

internal class PaymentCancelledBeforeStartException : Exception("Payment cancelled before submission")

/** One transaction: cancellation can stop preparation, never discard a submitted result. */
internal class PaymentSubmission {
    private enum class Stage { Preparing, Submitted, Cancelled }
    private val stage = AtomicReference(Stage.Preparing)
    private val cancelled = CompletableDeferred<Unit>()
    private val readingStarted = CompletableDeferred<Unit>()
    private val finished = CompletableDeferred<Unit>()
    val isFinished: Boolean get() = finished.isCompleted

    suspend fun <T> prepare(block: suspend () -> T): T = coroutineScope {
        if (stage.get() == Stage.Cancelled) throw PaymentCancelledBeforeStartException()
        val preparation = async { block() }
        try {
            select {
                cancelled.onAwait { throw PaymentCancelledBeforeStartException() }
                preparation.onAwait { it }
            }
        } finally {
            preparation.cancel()
        }
    }

    fun trySubmit(): Boolean = stage.compareAndSet(Stage.Preparing, Stage.Submitted)

    fun onReadingStarted() {
        if (stage.get() == Stage.Submitted && !finished.isCompleted) readingStarted.complete(Unit)
    }

    fun finish() { finished.complete(Unit) }

    suspend fun awaitReadingStarted(): Boolean = select {
        finished.onAwait { false }
        readingStarted.onAwait { !finished.isCompleted }
    }

    fun cancelBeforeSubmission(): Boolean {
        if (stage.compareAndSet(Stage.Preparing, Stage.Cancelled)) cancelled.complete(Unit)
        return stage.get() == Stage.Cancelled
    }
}
