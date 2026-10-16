package com.orthodox.charity.payment

import androidx.compose.ui.res.stringResource
import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.orthodox.charity.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class PaymentOutcomeIcons(val approved: BitmapPainter, val declined: BitmapPainter)

/** Decode and inspect both small images before the payment result, away from UI frames. */
@Composable
internal fun rememberPaymentOutcomeIcons(): PaymentOutcomeIcons? {
    val resources = LocalContext.current.resources
    return produceState<PaymentOutcomeIcons?>(null, resources) {
        value = withContext(Dispatchers.Default) {
            PaymentOutcomeIcons(loadOutcomePainter(resources, R.drawable.dialog_checked),
                loadOutcomePainter(resources, R.drawable.dialog_cancel))
        }
    }.value
}

private fun loadOutcomePainter(resources: Resources, id: Int): BitmapPainter {
    val bitmap = requireNotNull(BitmapFactory.decodeResource(resources, id))
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    var left = bitmap.width
    var top = bitmap.height
    var right = -1
    var bottom = -1
    for (y in 0 until bitmap.height) for (x in 0 until bitmap.width) {
        if ((pixels[y * bitmap.width + x] ushr 24) > 5) {
            left = minOf(left, x); top = minOf(top, y)
            right = maxOf(right, x); bottom = maxOf(bottom, y)
        }
    }
    val image = bitmap.asImageBitmap()
    return if (right < left) BitmapPainter(image) else BitmapPainter(image,
        srcOffset = IntOffset(left, top), srcSize = IntSize(right - left + 1, bottom - top + 1))
}

@Composable
internal fun PaymentOutcomeIcon(approved: Boolean, size: Dp, icons: PaymentOutcomeIcons?) {
    if (icons == null) return
    Image(if (approved) icons.approved else icons.declined,
        if (approved) stringResource(R.string.payment_icon_approved) else stringResource(R.string.payment_icon_declined),
        contentScale = ContentScale.Fit, modifier = Modifier.size(size))
}
