package com.orthodox.charity.payment

import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orthodox.charity.R
import com.orthodox.charity.ui.RedCrossRed
import kotlinx.coroutines.delay

/* Previous payment visual, kept commented for the experimental Figma 533:152 screen.
@Composable
internal fun RedCrossPaymentScreen(
    amountText: String,
    session: PaymentSession,
    animationActive: Boolean,
    onCancel: () -> Unit,
    onEnterPin: () -> Unit,
    onApprovalVisible: () -> Unit,
    onHome: () -> Unit,
    onRetry: () -> Unit
) {
    val fontFamily = LocalTextStyle.current.fontFamily
    val phase = session.phase
    val approved = phase == PaymentPhase.Approved
    val declined = phase == PaymentPhase.Declined || phase == PaymentPhase.Failed
    val result = approved || declined
    val presenting = phase == PaymentPhase.WaitingForCard || phase == PaymentPhase.UseChip ||
        phase == PaymentPhase.PresentAgain || phase == PaymentPhase.UseOtherInterface ||
        phase == PaymentPhase.UseMagReader
    val cardEntrance = remember { Animatable(0f) }

    LaunchedEffect(presenting, animationActive) {
        if (presenting && animationActive && cardEntrance.value < 1f) {
            cardEntrance.animateTo(1f, tween(1200, easing = LinearEasing))
        }
    }

    LaunchedEffect(phase, animationActive) {
        if (approved && animationActive) {
            delay(180)
            withFrameNanos { }
            onApprovalVisible()
        }
    }

    if (result) {
        RedCrossResultScreen(amountText, phase, animationActive, onHome, onRetry)
        return
    }
    if (phase == PaymentPhase.Processing || phase == PaymentPhase.ProcessingDelayed) {
        RedCrossProcessingScreen(amountText, animationActive,
            delayed = phase == PaymentPhase.ProcessingDelayed)
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
        val screenWidth = maxWidth
        val compact = maxHeight < 600.dp
        val titleSize = (screenWidth.value * (48f / 720f)).sp
        val amountSize = (screenWidth.value * (64f / 720f)).sp
        val qrLink = session.qrLink.takeIf { phase == PaymentPhase.WaitingForCard }
        val showingQr = phase == PaymentPhase.WaitingForCard &&
            (session.mixedReading || qrLink != null)
        val titleOffset by animateDpAsState(
            if (showingQr) -maxHeight * (274.5f / 1280f) else maxHeight * 0.008f,
            animationSpec = tween(if (animationActive) 450 else 0,
                easing = FastOutSlowInEasing), label = "qrTitleOffset")

        if (presenting) {
            RedCrossCardArt(Modifier.fillMaxSize(),
                animationActive, cardEntrance.value)
        }

        if (session.canCancel) {
            Image(painterResource(R.drawable.red_cross_cancel), contentDescription = stringResource(R.string.close),
                modifier = Modifier.align(Alignment.TopEnd)
                    .padding(top = maxHeight * (32f / 1280f),
                        end = maxWidth * (32f / 720f))
                    .size(maxWidth * (64f / 720f)).clip(CircleShape).clickable(onClick = onCancel),
                contentScale = ContentScale.Fit)
        }

        Column(Modifier.align(if (result) Alignment.TopCenter else Alignment.Center)
            .fillMaxWidth()
            .then(if (result) Modifier.padding(top = maxHeight * 0.05f)
                else Modifier.offset(y = titleOffset)),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.donation_title), fontWeight = FontWeight.Bold,
                fontSize = titleSize, lineHeight = titleSize,
                color = Color.Black, textAlign = TextAlign.Center)
            Spacer(Modifier.height(screenWidth * (16f / 720f)))
            Text(amountText, fontWeight = FontWeight.Bold,
                fontSize = amountSize, lineHeight = amountSize,
                color = Color.Black, textAlign = TextAlign.Center)
        }

        if (result) {
            Image(painterResource(if (approved) R.drawable.red_cross_success
                else R.drawable.red_cross_failure), null,
                Modifier.align(Alignment.Center).size(
                    maxWidth * (if (approved) 260f / 720f else 400f / 720f),
                    maxWidth * (if (approved) 201f / 720f else 400f / 720f)),
                contentScale = ContentScale.FillBounds)
            if (phase == PaymentPhase.Failed) {
                Text(stringResource(R.string.payment_not_made),
                    modifier = Modifier.align(Alignment.TopCenter)
                        .offset(y = maxHeight * 0.843f),
                    color = Color.Black, fontSize = if (compact) 14.sp else 16.sp,
                    textAlign = TextAlign.Center)
            }
            Text(if (approved) stringResource(R.string.approved) else if (phase == PaymentPhase.Failed) stringResource(R.string.error) else stringResource(R.string.declined),
                modifier = Modifier.align(Alignment.TopCenter)
                    .offset(y = maxHeight * 0.91f),
                color = Color.Black, fontWeight = FontWeight.Bold,
                fontSize = if (compact) 26.sp else 32.sp,
                textAlign = TextAlign.Center)
        } else {
            if (showingQr) {
                val qrDiameter = minOf(maxWidth * (604f / 720f), maxHeight * (604f / 1280f))
                Box(Modifier.fillMaxWidth().offset(y = maxHeight * (487f / 1280f)),
                    contentAlignment = Alignment.TopCenter) {
                    PaymentQrContent(qrLink, qrDiameter, compact = false,
                        animationActive = animationActive, redCross = true)
                }
            }
            if (!presenting && phase != PaymentPhase.PinEntering && phase != PaymentPhase.Idle) {
                CircularProgressIndicator(Modifier.align(Alignment.Center)
                    .offset(y = if (compact) 72.dp else 130.dp),
                    color = RedCrossRed)
            }
            if (phase == PaymentPhase.PinEntering) {
                Button(onClick = onEnterPin, modifier = Modifier.align(Alignment.Center)
                    .offset(y = if (compact) 85.dp else 145.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = RedCrossRed)) {
                    Text(stringResource(R.string.enter_pin_button), fontFamily = fontFamily)
                }
            }
            Text(redCrossCaption(phase, session.mixedReading),
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth().padding(horizontal = screenWidth * (82f / 720f),
                        vertical = maxHeight * (64f / 1280f)),
                fontWeight = FontWeight.Bold,
                fontSize = (screenWidth.value * (32f / 720f)).sp,
                lineHeight = (screenWidth.value * (32f / 720f)).sp,
                color = Color.Black, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun redCrossCaption(phase: PaymentPhase, mixedReading: Boolean): String = when (phase) {
    PaymentPhase.WaitingForCard -> if (mixedReading) stringResource(R.string.present_card_or_qr) else stringResource(R.string.present_card)
    PaymentPhase.UseChip -> stringResource(R.string.insert_card)
    PaymentPhase.PresentAgain -> stringResource(R.string.present_again)
    PaymentPhase.UseOtherInterface -> stringResource(R.string.other_reader)
    PaymentPhase.UseMagReader -> stringResource(R.string.swipe_card)
    PaymentPhase.PinEntering -> stringResource(R.string.pin_terminal)
    PaymentPhase.ProcessingDelayed -> stringResource(R.string.payment_delayed)
    PaymentPhase.Processing -> stringResource(R.string.payment_processing)
    PaymentPhase.Cancelling -> stringResource(R.string.payment_cancelling)
    PaymentPhase.Cancelled -> stringResource(R.string.payment_cancelled)
    PaymentPhase.Unknown -> stringResource(R.string.payment_unknown)
    else -> stringResource(R.string.payment_preparing)
}

@Composable
private fun RedCrossCardArt(modifier: Modifier, animationActive: Boolean, cardProgress: Float) {
    BoxWithConstraints(modifier) {
        val unit = maxWidth / 720f
        val waveTime = if (animationActive) {
            val transition = rememberInfiniteTransition(label = "red_cross_waves")
            transition.animateFloat(0f, 2000f,
                infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
                label = "red_cross_wave_time")
        } else null
        Canvas(Modifier.fillMaxSize()) {
            val scale = size.width / 720f
            val origin = Offset(size.width / 2f, -59f * scale)
            val time = waveTime?.value ?: 0f
            redCrossWaves.forEach { wave ->
                val opacity = wave.valueAt(time, WaveKey::opacity)
                val sizeScale = wave.valueAt(time, WaveKey::scale)
                drawCircle(wave.color.copy(alpha = opacity), wave.radius * scale * sizeScale,
                    origin, style = Stroke(width = 3f * scale))
            }
        }
        val cardTime = cardProgress * 1200f
        val x = motionValue(cardTime, 850f, 1200f, -8f, 1.5f, 0f)
        val y = motionValue(cardTime, 850f, 1200f, -90f, 4f, 0f)
        val rotation = motionValue(cardTime, 850f, 1200f, 4.99f, -0.8f, 0f)
        val cardScale = motionValue(cardTime, 850f, 1200f, 0.97f, 1.008f, 1f)
        val opacity = motionValue(cardTime, 300f, 700f, 0f, 0.85f, 1f)
        // The PNG is the complete Figma layer; its final rotation is already in the pixels.
        Image(painterResource(R.drawable.red_cross_card), null,
            Modifier.offset(x = unit * -123.66f, y = unit * -169.09f)
                .size(unit * 631.442f, unit * 635.71f)
                .graphicsLayer {
                    translationX = (unit * x).toPx()
                    translationY = (unit * y).toPx()
                    rotationZ = rotation
                    scaleX = cardScale
                    scaleY = cardScale
                    alpha = opacity
                },
            contentScale = ContentScale.FillBounds)
    }
}

private data class WaveKey(val time: Float, val opacity: Float, val scale: Float)

private data class RedCrossWave(
    val radius: Float,
    val color: Color,
    val keys: List<WaveKey>
) {
    fun valueAt(time: Float, value: (WaveKey) -> Float): Float {
        val endIndex = keys.indexOfFirst { time <= it.time }
        if (endIndex <= 0) return value(keys.first())
        val start = keys[endIndex - 1]
        val end = keys[endIndex]
        val fraction = ((time - start.time) / (end.time - start.time)).coerceIn(0f, 1f)
        return value(start) + (value(end) - value(start)) * waveEasing.transform(fraction)
    }
}

private val waveEasing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private val entranceEasing = CubicBezierEasing(0f, 0f, 0.58f, 1f)

private fun motionValue(
    time: Float, firstEnd: Float, secondEnd: Float,
    start: Float, middle: Float, end: Float
): Float = when {
    time <= firstEnd -> start + (middle - start) *
        entranceEasing.transform((time / firstEnd).coerceIn(0f, 1f))
    time < secondEnd -> middle + (end - middle) *
        waveEasing.transform(((time - firstEnd) / (secondEnd - firstEnd)).coerceIn(0f, 1f))
    else -> end
}

private val redCrossWaves = listOf(
    RedCrossWave(150f, RedCrossRed, listOf(WaveKey(0f, .216f, .978f),
        WaveKey(75f, .189f, .975f), WaveKey(681f, .916f, 1.045f),
        WaveKey(1287f, .189f, .975f), WaveKey(1894f, .916f, 1.045f),
        WaveKey(2000f, .216f, .978f))),
    RedCrossWave(86f, RedCrossRed, listOf(WaveKey(0f, .139f, .975f),
        WaveKey(606f, .671f, 1.045f), WaveKey(1212f, .139f, .975f),
        WaveKey(1819f, .671f, 1.045f), WaveKey(2000f, .139f, .975f))),
    RedCrossWave(198.6f, Color(0xFF176FC6), listOf(WaveKey(0f, .007f, 1.023f),
        WaveKey(375f, .004f, .975f), WaveKey(981f, .009f, 1.045f),
        WaveKey(1587f, .004f, .975f), WaveKey(1950f, .009f, 1.045f),
        WaveKey(2000f, .007f, 1.023f))),
    RedCrossWave(360f, RedCrossRed, listOf(WaveKey(0f, .057f, 1.009f),
        WaveKey(300f, .020f, .975f), WaveKey(906f, .095f, 1.045f),
        WaveKey(1512f, .020f, .975f), WaveKey(1950f, .095f, 1.045f),
        WaveKey(2000f, .057f, 1.009f))),
    RedCrossWave(292f, RedCrossRed, listOf(WaveKey(0f, .111f, .996f),
        WaveKey(225f, .051f, .975f), WaveKey(831f, .248f, 1.045f),
        WaveKey(1437f, .051f, .975f), WaveKey(1950f, .248f, 1.045f),
        WaveKey(2000f, .111f, .996f))),
    RedCrossWave(220f, RedCrossRed, listOf(WaveKey(0f, .167f, .985f),
        WaveKey(150f, .108f, .975f), WaveKey(756f, .522f, 1.045f),
        WaveKey(1362f, .108f, .975f), WaveKey(1969f, .522f, 1.045f),
        WaveKey(2000f, .167f, .985f)))
)

*/
