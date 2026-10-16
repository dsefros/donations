package com.orthodox.charity.payment

import java.math.BigDecimal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal interface PaymentBackend {
    suspend fun pay(amount: BigDecimal, onEvent: (PaymentEvent) -> Unit): AppPaymentResult
    suspend fun cancelReading()
    suspend fun close()
}

/** Android-independent controller: a fake backend can exercise the complete payment flow. */
internal class PaymentController(
    private val backend: PaymentBackend,
    private val scope: CoroutineScope,
    private val cleanupScope: CoroutineScope,
    private val startDelayMs: Long = 900
) {
    private val mutableSession = MutableStateFlow(PaymentSession())
    val session = mutableSession.asStateFlow()
    private var operation: Job? = null

    fun claimApprovalSignal(): Boolean {
        while (true) {
            val current = session.value
            if (current.phase != PaymentPhase.Approved || current.approvalSignalDelivered) return false
            if (mutableSession.compareAndSet(current, current.copy(approvalSignalDelivered = true))) return true
        }
    }

    fun start(amount: BigDecimal) {
        if (amount <= BigDecimal.ZERO) return
        if (!mutableSession.compareAndSet(PaymentSession(), PaymentSession(PaymentPhase.Preparing))) return
        operation = scope.launch {
            try {
                delay(startDelayMs)
                mutableSession.update { if (it.phase == PaymentPhase.Preparing)
                    it.copy(phase = PaymentPhase.WaitingForCard) else it }
                if (session.value.isTerminal || session.value.cancelRequested) {
                    mutableSession.update { if (it.cancelRequested && !it.isTerminal)
                        it.copy(phase = PaymentPhase.Cancelled) else it }
                    return@launch
                }
                val result = backend.pay(amount) { event -> mutableSession.update { it.accept(event) } }
                mutableSession.update {
                    if (it.isTerminal) it else it.copy(phase = if (it.cancelRequested &&
                        result != AppPaymentResult.Success && result != AppPaymentResult.Unknown)
                        PaymentPhase.Cancelled else when (result) {
                        AppPaymentResult.Success -> PaymentPhase.Approved
                        AppPaymentResult.Declined -> PaymentPhase.Declined
                        AppPaymentResult.Unknown -> PaymentPhase.Unknown
                        else -> PaymentPhase.Failed
                    })
                }
            } catch (_: PaymentCancelledBeforeStartException) {
                mutableSession.update { if (it.isTerminal) it else it.copy(
                    phase = PaymentPhase.Cancelled, cancelRequested = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableSession.update { if (it.isTerminal) it else it.copy(phase =
                    if (it.cardReadConfirmed || it.cancelRequested || it.phase == PaymentPhase.Processing ||
                        it.phase == PaymentPhase.ProcessingDelayed) PaymentPhase.Unknown else PaymentPhase.Failed) }
            } finally {
                withContext(NonCancellable) { backend.close() }
            }
        }
    }

    fun cancel(): Boolean {
        var preparing: Boolean
        while (true) {
            val current = session.value
            if (!current.canCancel) return false
            preparing = current.phase == PaymentPhase.Preparing
            if (mutableSession.compareAndSet(current, current.copy(
                phase = PaymentPhase.Cancelling, cancelRequested = true))) break
        }
        // Latch cancellation now; the backend moves blocking SDK calls to IO.
        cleanupScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                backend.cancelReading()
            } catch (_: Exception) {
                // Keep waiting for the actual transaction result rather than inviting a retry.
            } finally {
                if (preparing) {
                    operation?.cancel()
                    backend.close()
                    mutableSession.update { if (it.phase == PaymentPhase.Cancelling)
                        it.copy(phase = PaymentPhase.Cancelled) else it }
                }
            }
        }
        return true
    }

    fun dispose() {
        if (session.value.phase == PaymentPhase.Cancelled || session.value.phase == PaymentPhase.Cancelling) return
        if (cancel()) return
        operation?.cancel()
        cleanupScope.launch { backend.close() }
    }
}
