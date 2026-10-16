package com.orthodox.charity.payment

internal enum class PaymentPhase {
    Idle, Preparing, WaitingForCard, PinEntering, UseChip, PresentAgain,
    UseOtherInterface, UseMagReader, Processing, ProcessingDelayed,
    Cancelling, Approved, Declined, Failed, Unknown, Cancelled
}

internal sealed class PaymentEvent {
    data object Reading : PaymentEvent()
    data object MixedReading : PaymentEvent()
    data object QrOnlyReading : PaymentEvent()
    data object PinRequested : PaymentEvent()
    data object ChipRequested : PaymentEvent()
    data object ReadAgain : PaymentEvent()
    data object OtherInterfaceRequested : PaymentEvent()
    data object MagReaderRequested : PaymentEvent()
    data object Processing : PaymentEvent()
    data object ResponseDelayed : PaymentEvent()
    data class QrReceived(val link: String) : PaymentEvent()
    data class ResultMessage(val message: String) : PaymentEvent()
}

/** One immutable source of truth for the operation and its UI. */
internal data class PaymentSession(
    val phase: PaymentPhase = PaymentPhase.Idle,
    val readingObserved: Boolean = false,
    val cardReadConfirmed: Boolean = false,
    val cancelRequested: Boolean = false,
    val approvalSignalDelivered: Boolean = false,
    val mixedReading: Boolean = false,
    val qrLink: String? = null,
    val resultMessage: String? = null,
    val qrOnlyReading: Boolean = false,
    // A watchdog timeout is not proof that secure PIN entry has finished.
    val pinEntryCompleted: Boolean = false,
    // Keep the handoff history even if StateFlow skips a short-lived PIN phase.
    val pinEntryRequested: Boolean = false
) {
    val isTerminal: Boolean get() = phase in terminalPhases
    val canCancel: Boolean get() = !cardReadConfirmed && phase in readingPhases
    val result: AppPaymentResult? get() = when (phase) {
        PaymentPhase.Approved -> AppPaymentResult.Success
        PaymentPhase.Declined -> AppPaymentResult.Declined
        PaymentPhase.Failed -> AppPaymentResult.Error
        PaymentPhase.Unknown -> AppPaymentResult.Unknown
        else -> null
    }

    fun accept(event: PaymentEvent): PaymentSession {
        if (isTerminal || phase == PaymentPhase.Idle) return this
        if (cancelRequested) return this
        return when (event) {
            is PaymentEvent.ResultMessage -> copy(resultMessage = event.message.takeIf { it.isNotBlank() })
            PaymentEvent.Reading, PaymentEvent.MixedReading -> if (phase in processingPhases || phase == PaymentPhase.PinEntering) this
                else copy(phase = PaymentPhase.WaitingForCard, readingObserved = true,
                    mixedReading = event == PaymentEvent.MixedReading,
                    qrOnlyReading = false,
                    qrLink = if (event == PaymentEvent.MixedReading) qrLink else null)
            PaymentEvent.QrOnlyReading -> if (phase in processingPhases || phase == PaymentPhase.PinEntering) this
                else copy(phase = PaymentPhase.WaitingForCard, readingObserved = true,
                    mixedReading = true, qrOnlyReading = true)
            is PaymentEvent.QrReceived -> if (event.link.isBlank() || phase !in setOf(
                PaymentPhase.Preparing, PaymentPhase.WaitingForCard)) this else copy(
                phase = PaymentPhase.WaitingForCard, readingObserved = true,
                mixedReading = true, qrLink = event.link)
            PaymentEvent.PinRequested -> copy(phase = PaymentPhase.PinEntering, cardReadConfirmed = true,
                qrOnlyReading = false, pinEntryCompleted = false, pinEntryRequested = true)
            PaymentEvent.ChipRequested -> copy(phase = PaymentPhase.UseChip, readingObserved = true,
                qrOnlyReading = false)
            PaymentEvent.ReadAgain -> copy(phase = PaymentPhase.PresentAgain, readingObserved = true)
            PaymentEvent.OtherInterfaceRequested -> copy(phase = PaymentPhase.UseOtherInterface, readingObserved = true)
            PaymentEvent.MagReaderRequested -> copy(phase = PaymentPhase.UseMagReader, readingObserved = true,
                qrOnlyReading = false)
            PaymentEvent.Processing -> if (!readingObserved && !cardReadConfirmed) this else copy(
                phase = if (phase == PaymentPhase.ProcessingDelayed) phase else PaymentPhase.Processing,
                pinEntryCompleted = true,
                // Mixed readers also start exchange after a tap; an explicit QR-only mode is silent.
                cardReadConfirmed = cardReadConfirmed || !qrOnlyReading
            )
            PaymentEvent.ResponseDelayed -> if (phase == PaymentPhase.PinEntering) this
                else copy(phase = PaymentPhase.ProcessingDelayed)
        }
    }

    companion object {
        private val terminalPhases = setOf(PaymentPhase.Approved, PaymentPhase.Declined,
            PaymentPhase.Failed, PaymentPhase.Unknown, PaymentPhase.Cancelled)
        private val processingPhases = setOf(PaymentPhase.Processing, PaymentPhase.ProcessingDelayed)
        private val readingPhases = setOf(PaymentPhase.Preparing, PaymentPhase.WaitingForCard,
            PaymentPhase.UseChip, PaymentPhase.PresentAgain, PaymentPhase.UseOtherInterface, PaymentPhase.UseMagReader)
    }
}
