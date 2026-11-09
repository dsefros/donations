package com.orthodox.charity.payment

import com.orthodox.charity.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.orthodox.charity.ui.GoldDark
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos

/** Encode the actual payment link, never the decorative QR from the design. */
private const val QR_FRAME_SIZE = 512
private const val QR_PULSE_FRAMES = 28
private data class PaymentQrImage(val staticFrame: Bitmap, val frames: List<Bitmap>)

internal fun paymentQrPulseScale(phase: Float, modulePhase: Float): Float =
    0.78f + 0.22f * (1f + cos(phase + modulePhase)) / 2f

internal fun paymentQrMatrix(link: String, redCross: Boolean): BitMatrix {
    // Request individual modules so rounding applies to cells, not output pixels.
    return QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, 0, 0, mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to if (redCross) ErrorCorrectionLevel.H else ErrorCorrectionLevel.M,
        EncodeHintType.MARGIN to 4
    ))
}

private fun encodePaymentQr(link: String, redCross: Boolean): PaymentQrImage {
    val matrix = paymentQrMatrix(link, redCross)
    val findersBitmap = Bitmap.createBitmap(QR_FRAME_SIZE, QR_FRAME_SIZE, Bitmap.Config.ALPHA_8)
    val canvas = AndroidCanvas(findersBitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    val cell = findersBitmap.width.toFloat() / matrix.width
    val margin = 4
    val far = matrix.width - margin - 7
    val finders = listOf(margin to margin, far to margin, margin to far)
    val modules = FloatArray(matrix.width * matrix.height * 3)
    var moduleCount = 0
    for (y in 0 until matrix.height) {
        for (x in 0 until matrix.width) {
            if (!matrix[x, y] || finders.any { (fx, fy) -> x in fx until fx + 7 && y in fy until fy + 7 }) continue
            modules[moduleCount++] = (x + 0.5f) * cell
            modules[moduleCount++] = (y + 0.5f) * cell
            modules[moduleCount++] = ((x * 37 + y * 17 + x * y * 13) % 31) *
                (2f * PI.toFloat() / 31f)
        }
    }
    // Keep finder rings continuous while rounding their outer and inner corners.
    for ((x, y) in finders) {
        val left = x * cell
        val top = y * cell
        canvas.drawRoundRect(left, top, left + 7 * cell, top + 7 * cell, cell, cell, paint)
        canvas.drawRoundRect(left + cell, top + cell, left + 6 * cell, top + 6 * cell,
            cell * 0.6f, cell * 0.6f, clear)
        canvas.drawRoundRect(left + 2 * cell, top + 2 * cell,
            left + 5 * cell, top + 5 * cell,
            cell * 0.6f, cell * 0.6f, paint)
    }
    val path = Path()
    fun renderFrame(phase: Float?): Bitmap {
        val bitmap = Bitmap.createBitmap(QR_FRAME_SIZE, QR_FRAME_SIZE, Bitmap.Config.ALPHA_8)
        val frameCanvas = AndroidCanvas(bitmap)
        frameCanvas.drawBitmap(findersBitmap, 0f, 0f, paint)
        path.rewind()
        for (i in 0 until moduleCount step 3) {
            val scale = if (phase == null) 1f else paymentQrPulseScale(phase, modules[i + 2])
            val side = cell * scale
            val half = side / 2f
            val radius = side * (0.28f + 1f - scale)
            path.addRoundRect(modules[i] - half, modules[i + 1] - half,
                modules[i] + half, modules[i + 1] + half, radius, radius, Path.Direction.CW)
        }
        frameCanvas.drawPath(path, paint)
        bitmap.prepareToDraw()
        return bitmap
    }
    // Alpha-only masks cap the 20fps pulse cache at 7 MiB, prepared off the UI thread.
    val staticFrame = renderFrame(null)
    val frames = List(QR_PULSE_FRAMES) { renderFrame(it * 2f * PI.toFloat() / QR_PULSE_FRAMES) }
    return PaymentQrImage(staticFrame, frames)
}

private data class QrRender(val image: PaymentQrImage? = null, val failed: Boolean = false)

@Composable
internal fun PaymentQrContent(link: String?, diameter: Dp, compact: Boolean,
                              animationActive: Boolean, redCross: Boolean = false,
                              videoStyle: Boolean = false) {
    val qrDescription = stringResource(R.string.qr_description)
    val panelShape = RoundedCornerShape(diameter * if (videoStyle) 30f / 358f
        else if (compact) 30f / 173f else 60f / 604f)
    val contentPadding = if (videoStyle) 0.dp else if (compact) with(LocalDensity.current) { 16.toDp() }
        else diameter * (24f / 604f)
    val rendered = produceState(QrRender(), link, redCross) {
        value = QrRender()
        val paymentLink = link?.takeIf { it.isNotBlank() } ?: return@produceState
        value = withContext(Dispatchers.Default) {
            try { QrRender(image = encodePaymentQr(paymentLink, redCross)) }
            catch (_: WriterException) { QrRender(failed = true) }
            catch (_: IllegalArgumentException) { QrRender(failed = true) }
        }
    }.value
    val panelEntrance = remember { Animatable(if (redCross) 0f else 1f) }
    val imageEntrance = remember(link) { Animatable(if (redCross) 0f else 1f) }
    LaunchedEffect(animationActive) {
        if (redCross && animationActive) {
            panelEntrance.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        } else panelEntrance.snapTo(1f)
    }
    LaunchedEffect(rendered.image, animationActive, link) {
        when {
            !redCross -> imageEntrance.snapTo(1f)
            rendered.image == null -> imageEntrance.snapTo(0f)
            !animationActive -> imageEntrance.snapTo(1f)
            else -> imageEntrance.animateTo(1f,
                tween(500, delayMillis = 160, easing = FastOutSlowInEasing))
        }
    }
    Box(
        modifier = Modifier.size(diameter)
            .graphicsLayer {
                alpha = panelEntrance.value
                scaleX = 0.96f + 0.04f * panelEntrance.value
                scaleY = scaleX
                translationY = 12.dp.toPx() * (1f - panelEntrance.value)
            }
            .then(if (redCross) Modifier.background(
                Brush.verticalGradient(listOf(Color(0xFFE5453C), Color(0xFF8E2012))), panelShape)
                else Modifier.background(Color(0xFF82642F), panelShape))
            .border(if (videoStyle) diameter / 358f else 0.5.dp,
                Color.White.copy(alpha = 0.8f), panelShape)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        val image = rendered.image
        if (image != null) {
            val progress = if (animationActive) {
                val transition = rememberInfiniteTransition(label = "qr_module_pulse")
                transition.animateFloat(0f, QR_PULSE_FRAMES.toFloat(),
                    infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
                    label = "qr_module_phase")
            } else null
            val frameIndex = remember(progress) {
                derivedStateOf(structuralEqualityPolicy()) {
                    (progress?.value?.toInt() ?: 0).coerceIn(0, QR_PULSE_FRAMES - 1)
                }
            }
            val bitmapPaint = remember(image) {
                Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    color = android.graphics.Color.WHITE
                }
            }
            val destination = remember(image) { RectF() }
            Canvas(Modifier.fillMaxSize().graphicsLayer {
                alpha = imageEntrance.value
                scaleX = 0.94f + 0.06f * imageEntrance.value
                scaleY = scaleX
            }.semantics {
                contentDescription = qrDescription
            }) {
                val frame = if (animationActive) image.frames[frameIndex.value] else image.staticFrame
                drawIntoCanvas { composeCanvas ->
                    destination.set(0f, 0f, size.width, size.height)
                    composeCanvas.nativeCanvas.drawBitmap(frame, null, destination, bitmapPaint)
                }
            }
        } else if (rendered.failed) {
            Text(stringResource(R.string.qr_failed), color = Color.White,
                textAlign = TextAlign.Center)
        }
        if (!rendered.failed && (image == null || imageEntrance.value < 1f)) {
            CircularProgressIndicator(
                modifier = Modifier.graphicsLayer {
                    alpha = if (image == null) 1f else 1f - imageEntrance.value
                }, color = if (redCross) Color.White else GoldDark)
        }
    }
}
