package com.orthodox.charity.payment

import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.orthodox.charity.R
import com.orthodox.charity.ui.RedCrossRed
import kotlinx.coroutines.delay

@Composable
internal fun RedCrossResultScreen(
    amountText: String,
    phase: PaymentPhase,
    animationActive: Boolean,
    onHome: () -> Unit,
    onRetry: () -> Unit
) {
    val success = phase == PaymentPhase.Approved
    var seconds by remember(phase) { mutableIntStateOf(if (success) 15 else 30) }
    LaunchedEffect(phase, animationActive) {
        while (animationActive && seconds > 0) {
            delay(1_000)
            seconds--
            if (seconds == 0) onHome()
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
        val unit = maxWidth / 720f
        val vertical = maxHeight / 1280f
        Box(Modifier.offset(x = unit * 592f, y = vertical * 32f).size(unit * 96f)
            .border(BorderStroke(unit * 2f, RedCrossRed), CircleShape),
            contentAlignment = Alignment.Center) {
            Text(seconds.toString(), color = RedCrossRed, fontSize = (unit.value * 36f).sp)
        }
        RedCrossOutcomeIcon(success, unit, vertical, animationActive)
        Text(if (success) stringResource(R.string.thanks) else stringResource(R.string.payment_failed),
            Modifier.resultSlot(50f, 566f, 620f, 65f, unit, vertical),
            color = if (success) Color(0xFF3FC847) else RedCrossRed,
            fontWeight = FontWeight.Bold, fontSize = (unit.value * 48f).sp,
            textAlign = TextAlign.Center)
        Box(Modifier.resultSlot(32f, 679f, 656f, 164f, unit, vertical)
            .background(if (success) Color(0xFFF4F6F8) else Color(0xFFFFE9E8),
                RoundedCornerShape(unit * 30f))) {
            Text(stringResource(R.string.donation_amount),
                Modifier.align(Alignment.TopCenter).offset(y = vertical * 32f),
                color = Color.Black, fontSize = (unit.value * 32f).sp)
            Text(amountText, Modifier.align(Alignment.TopCenter)
                .offset(y = vertical * 79f), color = Color.Black,
                fontWeight = FontWeight.Bold, fontSize = (unit.value * 64f).sp)
        }
        if (success) {
            Box(Modifier.resultSlot(32f, 875f, 656f, 200f, unit, vertical)
                .background(Color(0xFFE7F9E8), RoundedCornerShape(unit * 30f)))
            Image(painterResource(R.drawable.red_cross_support_flower), null,
                Modifier.resultSlot(61f, 904f, 117f, 141f, unit, vertical),
                contentScale = ContentScale.FillBounds)
            Text(stringResource(R.string.support_thanks),
                Modifier.resultSlot(210f, 926f, 425f, 110f, unit, vertical),
                color = Color.Black, fontSize = (unit.value * 32f).sp,
                lineHeight = (unit.value * 36f).sp)
            RedCrossResultButton(stringResource(R.string.home), 1136f, 112f, unit, vertical,
                filled = true, onClick = onHome)
        } else {
            if (phase != PaymentPhase.Declined) {
                Text(stringResource(R.string.payment_not_made),
                    Modifier.resultSlot(32f, 886f, 656f, 64f, unit, vertical),
                    color = RedCrossRed, fontWeight = FontWeight.Bold,
                    fontSize = (unit.value * 48f).sp, textAlign = TextAlign.Center)
            }
            RedCrossResultButton(stringResource(R.string.retry), 992f, 112f, unit, vertical,
                filled = true, onClick = onRetry)
            RedCrossResultButton(stringResource(R.string.home), 1136f, 112f, unit, vertical,
                filled = false, onClick = onHome)
        }
    }
}

@Composable
private fun RedCrossOutcomeIcon(success: Boolean, unit: Dp, vertical: Dp,
                                animationActive: Boolean) {
    val entrance = remember(success) { Animatable(0f) }
    LaunchedEffect(success, animationActive) {
        if (animationActive && entrance.value < 1f) {
            entrance.animateTo(1f, tween(1_200, easing = LinearEasing))
        }
    }
    val time = entrance.value
    val finalImageAlpha = ((time - .9f) / .1f).coerceIn(0f, 1f)
    Box(Modifier.resultSlot(172f, 194f, 376f, 312f, unit, vertical)) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - finalImageAlpha }) {
            val artScale = minOf(size.width / 376f, size.height / 312f)
            val center = Offset(188f, 156f)
            withTransform({
                translate((size.width - 376f * artScale) / 2f,
                    (size.height - 312f * artScale) / 2f)
                scale(artScale, artScale, pivot = Offset.Zero)
            }) {
                val circle = FastOutSlowInEasing.transform((time / .28f).coerceIn(0f, 1f))
                if (circle > 0f) {
                    drawCircle(Brush.radialGradient(listOf(
                        if (success) Color(0x8057D975) else Color(0x80EF695A),
                        Color.Transparent),
                        center, 130f * circle), 130f * circle, center, alpha = circle)
                    drawCircle((if (success) Color(0xFFE7F9E8) else Color(0xFFFFE9E8))
                        .copy(alpha = circle), 96f * circle, center)
                }

                if (success) {
                    val check = ((time - .25f) / .42f).coerceIn(0f, 1f)
                    val start = Offset(154f, 157f)
                    val corner = Offset(178f, 181f)
                    val end = Offset(221f, 133f)
                    if (check > 0f) {
                        val first = (check / .36f).coerceIn(0f, 1f)
                        drawLine(Color(0xFF41C45E), start,
                            Offset(start.x + (corner.x - start.x) * first,
                                start.y + (corner.y - start.y) * first),
                            strokeWidth = 14f, cap = StrokeCap.Round)
                    }
                    if (check > .36f) {
                        val second = ((check - .36f) / .64f).coerceIn(0f, 1f)
                        drawLine(Color(0xFF41C45E), corner,
                            Offset(corner.x + (end.x - corner.x) * second,
                                corner.y + (end.y - corner.y) * second),
                            strokeWidth = 14f, cap = StrokeCap.Round)
                    }
                }

                val burst = FastOutSlowInEasing.transform(((time - .55f) / .45f).coerceIn(0f, 1f))
                if (burst > 0f) {
                    fun burstPoint(x: Float, y: Float): Offset = Offset(
                        center.x + (x - center.x) * (.55f + .45f * burst),
                        center.y + (y - center.y) * (.55f + .45f * burst))
                    listOf(
                        Triple(Offset(68f, 26f), Offset(91f, 51f),
                            if (success) Color(0xFFB0EFBE) else Color(0xFFFF6B58)),
                        Triple(Offset(323f, 55f), Offset(300f, 78f),
                            if (success) Color(0xFFB0EFBE) else Color(0xFFFF6B58)),
                        Triple(Offset(64f, 226f), Offset(36f, 255f),
                            if (success) Color(0xFF13C8A1) else RedCrossRed),
                        Triple(Offset(288f, 247f), Offset(310f, 270f),
                            if (success) Color(0xFFB2EFC0) else Color(0xFFFDB3AA))
                    ).forEach { (from, to, color) ->
                        drawLine(color.copy(alpha = burst), burstPoint(from.x, from.y),
                            burstPoint(to.x, to.y), strokeWidth = 19f * burst,
                            cap = StrokeCap.Round)
                    }
                    listOf(
                        Offset(49f, 98f) to
                            if (success) Color(0xFF60D27D) else Color(0xFFE41A00),
                        Offset(11f, 157f) to
                            if (success) Color(0xFF91E9BD) else Color(0xFFFDB3AA),
                        Offset(365f, 136f) to
                            if (success) Color(0xFF19CF99) else RedCrossRed,
                        Offset(327f, 195f) to
                            if (success) Color(0xFF9DE8B5) else Color(0xFFFDB3AA)
                    ).forEach { (point, color) ->
                        drawCircle(color.copy(alpha = burst), 11f * burst,
                            burstPoint(point.x, point.y))
                    }
                }
            }
        }
        Image(painterResource(if (success) R.drawable.red_cross_success_v2
            else R.drawable.red_cross_failure_v2), null,
            Modifier.fillMaxSize().graphicsLayer { alpha = finalImageAlpha },
            contentScale = ContentScale.Fit)
        if (!success) RedCrossFailureCross(time)
    }
}

@Composable
private fun RedCrossResultButton(label: String, y: Float, height: Float, unit: Dp,
                                 vertical: Dp, filled: Boolean, onClick: () -> Unit) {
    val shape = CircleShape
    Box(Modifier.resultSlot(32f, y, 656f, height, unit, vertical)
        .clip(shape)
        .background(if (filled) RedCrossRed else Color.White, shape)
        .then(if (filled) Modifier else Modifier.border(BorderStroke(unit, RedCrossRed), shape))
        .clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, color = if (filled) Color.White else Color.Black,
            fontWeight = FontWeight.Bold, fontSize = (unit.value * 32f).sp)
    }
}

@Composable
private fun RedCrossFailureCross(time: Float) {
    val progress = ((time - .25f) / .42f).coerceIn(0f, 1f)
    Canvas(Modifier.fillMaxSize()) {
        val artScale = minOf(size.width / 376f, size.height / 312f)
        withTransform({
            translate((size.width - 376f * artScale) / 2f,
                (size.height - 312f * artScale) / 2f)
            scale(artScale, artScale, pivot = Offset.Zero)
        }) {
            val first = (progress / .5f).coerceIn(0f, 1f)
            val second = ((progress - .5f) / .5f).coerceIn(0f, 1f)
            if (first > 0f) drawLine(RedCrossRed, Offset(162.5f, 139.5f),
                Offset(162.5f + 50.4f * first, 139.5f + 50.4f * first),
                strokeWidth = 15f, cap = StrokeCap.Round)
            if (second > 0f) drawLine(RedCrossRed, Offset(212.9f, 139.5f),
                Offset(212.9f - 50.4f * second, 139.5f + 50.4f * second),
                strokeWidth = 15f, cap = StrokeCap.Round)
        }
    }
}

private fun Modifier.resultSlot(x: Float, y: Float, width: Float, height: Float,
                                unit: Dp, vertical: Dp): Modifier =
    offset(x = unit * x, y = vertical * y).size(unit * width, vertical * height)
