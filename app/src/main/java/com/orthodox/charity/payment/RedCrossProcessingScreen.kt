package com.orthodox.charity.payment

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.orthodox.charity.R
import kotlin.math.PI
import kotlin.math.cos

@Composable
internal fun RedCrossProcessingScreen(
    amountText: String,
    animationActive: Boolean,
    delayed: Boolean
) {
    val rotation = if (animationActive) {
        rememberInfiniteTransition(label = "paymentProcessing").animateFloat(
            0f, 360f,
            infiniteRepeatable(tween(1_600, easing = LinearEasing), RepeatMode.Restart),
            label = "processingRotation"
        )
    } else null

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White).clipToBounds()) {
        val unit = maxWidth / 720f
        val vertical = maxHeight / 1280f
        Image(painterResource(R.drawable.red_cross_processing_glow), null,
            Modifier.align(Alignment.Center).requiredSize(unit * 1096f),
            contentScale = ContentScale.Fit)

        Box(Modifier.align(Alignment.TopCenter).offset(y = vertical * 44.5f)
            .fillMaxWidth().height(vertical * 72f), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.donation_title), color = Color.Black,
                fontWeight = FontWeight.Bold, fontSize = (unit.value * 48f).sp,
                lineHeight = (unit.value * 48f).sp, textAlign = TextAlign.Center)
        }
        Box(Modifier.align(Alignment.TopCenter).offset(y = vertical * 111.5f)
            .fillMaxWidth().height(vertical * 80f), contentAlignment = Alignment.Center) {
            Text(amountText, color = Color.Black, fontWeight = FontWeight.Bold,
                fontSize = (unit.value * 64f).sp, lineHeight = (unit.value * 64f).sp,
                textAlign = TextAlign.Center)
        }

        Box(Modifier.align(Alignment.Center).size(unit * 406f),
            contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.red_cross_processing_backplate), null,
                Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            Box(Modifier.size(unit * 380f)) {
                Image(painterResource(R.drawable.red_cross_processing_track), null,
                    Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                Box(Modifier.fillMaxSize().graphicsLayer {
                    rotationZ = rotation?.value ?: 0f
                }) {
                    // Rotate the cropped arc around the full ring's center.
                    Image(painterResource(R.drawable.red_cross_processing_arc), null,
                        Modifier.offset(x = unit * 207.86f, y = unit * 2.28f)
                            .size(unit * 172.14f, unit * 359.114f),
                        contentScale = ContentScale.FillBounds)
                }
            }
            Image(painterResource(R.drawable.red_cross_processing_logo),
                stringResource(R.string.red_cross_name), Modifier.size(unit * 160f),
                contentScale = ContentScale.Fit)
        }

        val caption = stringResource(if (delayed) R.string.payment_delayed
            else R.string.red_cross_payment_processing)
        val captionStyle = LocalTextStyle.current.copy(color = Color.Black,
            fontWeight = FontWeight.Bold, fontSize = (unit.value * 32f).sp,
            lineHeight = (unit.value * 36f).sp, textAlign = TextAlign.Center)
        val captionHeight = if (delayed) 100f else 59f
        Box(Modifier.align(Alignment.TopCenter)
            .offset(y = vertical * (936.5f - captionHeight / 2f))
            .size(unit * 556f, vertical * captionHeight), contentAlignment = Alignment.Center) {
            if (delayed) {
                Text(caption, style = captionStyle)
            } else {
                Row(Modifier.clearAndSetSemantics { contentDescription = caption },
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(caption, style = captionStyle)
                    repeat(3) { index ->
                        Text(".", style = captionStyle, modifier = Modifier.graphicsLayer {
                            alpha = if (rotation == null) 1f else {
                                val phase = rotation.value * PI.toFloat() / 180f - index * 0.9f
                                0.25f + 0.75f * (1f + cos(phase)) / 2f
                            }
                        })
                    }
                }
            }
        }
    }
}
