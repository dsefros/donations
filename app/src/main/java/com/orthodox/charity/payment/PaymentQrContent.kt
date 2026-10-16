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
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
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
private data class PaymentQrImage(val finders: Bitmap, val modules: FloatArray,
                                  val cell: Float)

internal fun paymentQrMatrix(link: String, redCross: Boolean): BitMatrix {
    // Request individual modules so rounding applies to cells, not output pixels.
    return QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, 0, 0, mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        // The central logo needs the higher error correction budget.
        EncodeHintType.ERROR_CORRECTION to if (redCross) ErrorCorrectionLevel.H else ErrorCorrectionLevel.M,
        EncodeHintType.MARGIN to 4
    ))
}

private fun encodePaymentQr(link: String, redCross: Boolean): PaymentQrImage {
    val matrix = paymentQrMatrix(link, redCross)
    val findersBitmap = Bitmap.createBitmap(768, 768, Bitmap.Config.ARGB_8888)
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
    // Empty cells and the four-module quiet zone stay transparent over the panel.
    return PaymentQrImage(findersBitmap, modules.copyOf(moduleCount), cell)
}

private data class QrRender(val image: PaymentQrImage? = null, val failed: Boolean = false)

@Composable
internal fun PaymentQrContent(link: String?, diameter: Dp, compact: Boolean,
                              animationActive: Boolean, redCross: Boolean = false) {
    val qrDescription = stringResource(R.string.qr_description)
    val panelShape = RoundedCornerShape(diameter * if (compact) 30f / 173f else 60f / 604f)
    val contentPadding = if (compact) with(LocalDensity.current) { 16.toDp() }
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
            .border(0.5.dp, Color.White.copy(alpha = 0.8f), panelShape)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        val image = rendered.image
        if (image != null) {
            val progress = if (animationActive) {
                val transition = rememberInfiniteTransition(label = "qr_module_pulse")
                transition.animateFloat(0f, 2f * PI.toFloat(),
                    infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
                    label = "qr_module_phase").value
            } else 0f
            val bitmapPaint = remember(image) {
                Paint(Paint.FILTER_BITMAP_FLAG)
            }
            val modulesPaint = remember(image) {
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
            }
            val modulesPath = remember(image) {
                Path()
            }
            Canvas(Modifier.fillMaxSize().graphicsLayer {
                alpha = imageEntrance.value
                scaleX = 0.94f + 0.06f * imageEntrance.value
                scaleY = scaleX
            }.semantics {
                contentDescription = qrDescription
            }) {
                drawIntoCanvas { composeCanvas ->
                    val canvas = composeCanvas.nativeCanvas
                    canvas.drawBitmap(image.finders, null,
                        RectF(0f, 0f, size.width, size.height), bitmapPaint)
                    modulesPath.rewind()
                    for (i in image.modules.indices step 3) {
                        val x = image.modules[i]
                        val y = image.modules[i + 1]
                        val scale = if (animationActive)
                            0.78f + 0.22f * (1f + cos(progress + image.modules[i + 2])) / 2f
                            else 1f
                        val side = image.cell * scale
                        val half = side / 2f
                        val radius = side * (0.28f + 1f - scale)
                        modulesPath.addRoundRect(x - half, y - half, x + half, y + half,
                            radius, radius, Path.Direction.CW)
                    }
                    canvas.save()
                    val width = image.finders.width.toFloat()
                    canvas.scale(size.width / width, size.height / width)
                    canvas.drawPath(modulesPath, modulesPaint)
                    canvas.restore()
                }
            }
            if (redCross) {
                Image(painterResource(R.drawable.red_cross_qr_logo), null,
                    Modifier.size(diameter * (120f / 604f)).graphicsLayer {
                        alpha = imageEntrance.value
                        scaleX = 0.94f + 0.06f * imageEntrance.value
                        scaleY = scaleX
                    })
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
