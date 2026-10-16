package com.orthodox.charity.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.orthodox.charity.BuildConfig
import com.orthodox.charity.R
import com.orthodox.charity.payment.PendingPayment
import com.orthodox.charity.payment.formatDonationAmount
import java.text.DateFormat
import java.util.Date

@Composable
internal fun PaymentRecoveryDialog(
    pending: PendingPayment?,
    busy: Boolean,
    error: String?,
    onCheck: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val font = LocalTextStyle.current.fontFamily
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.payment_recovery_title), fontFamily = font) },
        text = {
            Column {
                if (pending != null) {
                    val amount = pending.amount.toBigDecimalOrNull()?.let(::formatDonationAmount)
                        ?.let { if (BuildConfig.RED_CROSS_DESIGN) it.replace("₽", "֏") else it }.orEmpty()
                    val started = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                        .format(Date(pending.startedAt))
                    Text(stringResource(R.string.payment_recovery_details, amount, started), fontFamily = font)
                }
                Text(stringResource(R.string.payment_recovery_instructions), fontFamily = font)
                TextButton(onClick = onCheck, enabled = !busy, shape = CircleShape) {
                    Text(stringResource(R.string.payment_recovery_check), fontFamily = font)
                }
                if (error != null) Text(error, fontFamily = font)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !busy, shape = CircleShape) {
                Text(stringResource(R.string.payment_recovery_unlock), fontFamily = font)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy, shape = CircleShape) {
                Text(stringResource(R.string.cancel), fontFamily = font)
            }
        }
    )
}
