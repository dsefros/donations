package com.orthodox.charity.payment

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import com.orthodox.charity.R
import kotlinx.coroutines.delay

@Composable
internal fun PaymentTopWaves(tall: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "top_reader_waves")
    val progress = transition.animateFloat(0f, 1f,
        infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "top_wave_progress")
    Canvas(modifier) {
        val origin = Offset(size.width / 2f, -size.height * if (tall) 4f / 1600f else 9f / 480f)
        val maxRadius = size.width * if (tall) 233f / 720f else 99f / 480f
        repeat(3) { index ->
            val phase = (progress.value + index / 3f) % 1f
            val radius = maxRadius * (0.18f + 0.82f * phase)
            val opacity = (1f - phase) * 0.59f
            drawCircle(Color(0xFFE8C990).copy(alpha = opacity * 0.2f), radius, origin,
                style = Stroke(size.width / 160f))
            drawCircle(Color(0xFFC09A55).copy(alpha = opacity), radius, origin,
                style = Stroke(size.width / 360f))
        }
    }
}

@Composable
internal fun PaymentCornerCard(width: Dp, height: Dp, tall: Boolean) {
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(180)
        while (true) {
            entrance.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
            delay(1200)
            entrance.animateTo(0f, tween(1000, easing = FastOutSlowInEasing))
            delay(500)
        }
    }
    val cardWidth = width * if (tall) 544f / 720f else 214.497f / 480f
    val cardHeight = cardWidth * 354f / 544f
    // This existing asset matches the gold card in the Figma component.
    Image(bitmap = ImageBitmap.imageResource(R.drawable.card_presenting_custom),
        contentDescription = null, contentScale = ContentScale.Fit, filterQuality = FilterQuality.High,
        modifier = Modifier.offset(
            x = width * if (tall) 322f / 720f else 324.184f / 480f,
            y = height * if (tall) 138.763f / 1600f else 45.483f / 480f
        ).size(cardWidth, cardHeight).graphicsLayer {
            translationX = cardWidth.toPx() * 1.35f * (1f - entrance.value)
            translationY = -cardHeight.toPx() * 0.45f * (1f - entrance.value)
            rotationZ = 17.82f + 6f * (1f - entrance.value)
        })
}
