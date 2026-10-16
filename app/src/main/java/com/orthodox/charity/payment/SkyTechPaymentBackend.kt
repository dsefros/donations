package com.orthodox.charity.payment

import android.content.Context
import android.util.Log
import com.skytech.smartskyposlib.State
import com.skytech.smartskyposlib.TransactionParams
import java.math.BigDecimal

internal class SkyTechPaymentBackend(context: Context) : PaymentBackend {
    private val client = SmartSkyPosHeadlessClient(context)
    override suspend fun pay(amount: BigDecimal, onEvent: (PaymentEvent) -> Unit): AppPaymentResult {
        val result = try { client.payment(TransactionParams(amount), onStateChanged = { state, _ ->
            val event = when (state) {
                State.CARD_READING.code -> PaymentEvent.Reading
                State.QR_AND_CARD_READING.code -> PaymentEvent.MixedReading
                State.QR_READING.code -> PaymentEvent.QrOnlyReading
                State.PIN_CODE_ENTERING.code -> PaymentEvent.PinRequested
                State.USE_CHIP_READER.code -> PaymentEvent.ChipRequested
                State.PRESENT_CARD_AGAIN.code -> PaymentEvent.ReadAgain
                State.USE_OTHER_INTERFACE.code -> PaymentEvent.OtherInterfaceRequested
                State.USE_MAG_READER.code -> PaymentEvent.MagReaderRequested
                State.CONNECTING.code, State.DATA_EXCHANGE.code -> PaymentEvent.Processing
                else -> null
            }
            // Record only state codes/types, never card data, PIN, payment links or messages.
            Log.i("PaymentFlow", "SDK state=$state event=${event?.javaClass?.simpleName ?: "unmapped"}")
            if (event != null) onEvent(event)
        }, onQrReading = { link ->
            if (!link.isNullOrBlank()) {
                Log.i("PaymentFlow", "SDK QR callback received")
                onEvent(PaymentEvent.QrReceived(link))
            }
        }, onResponseDelayed = {
            Log.w("PaymentFlow", "SDK transaction reply still pending")
            onEvent(PaymentEvent.ResponseDelayed)
        })
        } catch (_: PaymentOutcomeUnknownException) {
            Log.w("PaymentFlow", "SDK transaction reply lost; outcome unknown")
            return AppPaymentResult.Unknown
        }
        val approved = result.isApproved == true || (result.code == 0 && result.rc == "00")
        Log.i("PaymentFlow", "SDK transaction returned approved=$approved")
        val message = result.message
        if (!approved && !message.isNullOrBlank()) {
            onEvent(PaymentEvent.ResultMessage(message))
        }
        return if (approved) AppPaymentResult.Success else AppPaymentResult.Declined
    }
    override suspend fun cancelReading() = client.cancelCardReading()
    override suspend fun close() = client.close()
}
