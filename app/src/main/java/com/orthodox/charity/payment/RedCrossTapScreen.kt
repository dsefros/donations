package com.orthodox.charity.payment

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale as scaleDraw
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orthodox.charity.R
import com.orthodox.charity.ui.RedCrossRed
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val RedCrossPresentationBackground = Color(0xFFE1E1DF)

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
    val approvalCallback by rememberUpdatedState(onApprovalVisible)
    LaunchedEffect(session.phase, animationActive) {
        if (session.phase == PaymentPhase.Approved && animationActive) {
            delay(180)
            withFrameNanos { }
            approvalCallback()
        }
    }
    val result = session.phase in setOf(PaymentPhase.Approved, PaymentPhase.Declined, PaymentPhase.Failed)
    val processing = session.phase == PaymentPhase.Processing || session.phase == PaymentPhase.ProcessingDelayed
    // Instructional motion never advances the actual payment session.
    Crossfade(targetState = when { result -> 2; processing -> 1; else -> 0 },
        animationSpec = tween(if (animationActive) 400 else 0), label = "tapPaymentStage") { stage ->
        when (stage) {
            2 -> RedCrossResultScreen(amountText, session.phase, animationActive, onHome, onRetry)
            1 -> RedCrossProcessingScreen(amountText, animationActive,
                delayed = session.phase == PaymentPhase.ProcessingDelayed)
            else -> RedCrossTapPresentation(amountText, session, animationActive, onCancel, onEnterPin)
        }
    }
}

@Composable
private fun RedCrossTapPresentation(
    amountText: String,
    session: PaymentSession,
    animationActive: Boolean,
    onCancel: () -> Unit,
    onEnterPin: () -> Unit
) {
    val phase = session.phase
    val presenting = phase in setOf(PaymentPhase.WaitingForCard, PaymentPhase.UseChip,
        PaymentPhase.PresentAgain, PaymentPhase.UseOtherInterface, PaymentPhase.UseMagReader)
    val showingQr = phase == PaymentPhase.WaitingForCard &&
        (session.mixedReading || session.qrLink != null)
    BoxWithConstraints(Modifier.fillMaxSize().background(RedCrossPresentationBackground).clipToBounds()) {
        // Scale artwork uniformly; let the QR use the height left by measured text.
        val unit = minOf(maxWidth / 720f, maxHeight / 1600f)
        val videoSize = unit * 526f
        val videoShape = RoundedCornerShape(unit * 30f)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.fillMaxWidth().padding(top = unit * 110.5f),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.donation_title), color = Color.Black, fontWeight = FontWeight.Bold,
                    fontSize = (unit.value * 48f).sp, lineHeight = (unit.value * 58f).sp,
                    textAlign = TextAlign.Center)
                Spacer(Modifier.height(unit * 4f))
                Text(amountText, fontWeight = FontWeight.Bold, color = Color.Black,
                    fontSize = (unit.value * 64f).sp, lineHeight = (unit.value * 76f).sp,
                    textAlign = TextAlign.Center)
            }
            if (presenting && !session.qrOnlyReading) {
                Text(if (phase == PaymentPhase.WaitingForCard) stringResource(R.string.payment_present_card_label)
                    else tapCaption(phase, false, false),
                    Modifier.fillMaxWidth().padding(top = unit * 24f, bottom = unit * 24f),
                    color = Color.Black, fontSize = (unit.value * 32f).sp,
                    lineHeight = (unit.value * 40f).sp, textAlign = TextAlign.Center)
                Box(Modifier.fillMaxWidth().then(if (showingQr) Modifier.height(videoSize)
                    else Modifier.weight(1f)), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(videoSize).clip(videoShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFFE5453C), Color(0xFF8E2012))))
                        .border(unit, Brush.linearGradient(0f to Color.White.copy(alpha = .8f),
                            .5f to Color.White.copy(alpha = .5f), .75f to Color.Transparent,
                            1f to Color.White.copy(alpha = .8f)), videoShape)
                        .padding(unit * 9f)) {
                        RedCrossCardVideo(Modifier.fillMaxSize().clip(videoShape),
                            playbackActive = animationActive &&
                                (phase == PaymentPhase.WaitingForCard || phase == PaymentPhase.PresentAgain))
                    }
                }
            } else if (!showingQr) {
                Spacer(Modifier.weight(1f))
            }
            if (showingQr) {
                if (!session.qrOnlyReading) {
                    Row(Modifier.width(unit * 532f).padding(vertical = unit * 24f),
                        verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.payment_method_line_left), null,
                            Modifier.weight(1f).height(unit * 2f), contentScale = ContentScale.FillBounds)
                        Text(stringResource(R.string.payment_method_or),
                            Modifier.padding(horizontal = unit * 16f), color = Color.Black,
                            fontSize = (unit.value * 32f).sp, lineHeight = (unit.value * 40f).sp)
                        Image(painterResource(R.drawable.payment_method_line_right), null,
                            Modifier.weight(1f).height(unit * 2f), contentScale = ContentScale.FillBounds)
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.BottomCenter) {
                    val qrSize = minOf(maxWidth * (532f / 720f), maxHeight)
                    if (qrSize > 0.dp) {
                        Box(Modifier.size(qrSize)) {
                            PaymentQrContent(session.qrLink, qrSize, compact = false,
                                animationActive = animationActive, redCross = true, videoStyle = true)
                        }
                    }
                }
            }
            if (showingQr || !presenting) {
                Text(if (showingQr) stringResource(R.string.payment_scan_qr_label)
                    else tapCaption(phase, false, session.qrOnlyReading),
                    Modifier.fillMaxWidth().padding(start = unit * 82f, end = unit * 82f,
                        top = unit * if (showingQr) 24f else 48f, bottom = unit * 57.5f),
                    fontWeight = FontWeight.Normal, color = Color.Black,
                    fontSize = (unit.value * 32f).sp, lineHeight = (unit.value * 40f).sp,
                    textAlign = TextAlign.Center)
            } else Spacer(Modifier.height(unit * 57.5f))
        }
        if (!presenting && phase != PaymentPhase.PinEntering && phase != PaymentPhase.Idle) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = RedCrossRed)
        }
        if (phase == PaymentPhase.PinEntering) {
            Button(onClick = onEnterPin, modifier = Modifier.align(Alignment.Center),
                shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = RedCrossRed)) {
                Text(stringResource(R.string.enter_pin_button))
            }
        }
        if (session.canCancel) {
            Box(Modifier.align(Alignment.TopEnd).padding(12.dp).size(48.dp)
                .clip(CircleShape).clickable(onClick = onCancel), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.tap_close), stringResource(R.string.cancel_operation),
                    Modifier.size((unit * 64f).coerceAtMost(40.dp)), contentScale = ContentScale.Fit)
            }
        }
    }
}

@Composable
private fun TapCardIllustration(modifier: Modifier, animationActive: Boolean, contactless: Boolean) {
    val clock = remember { Animatable(0f) }
    var touch by remember { mutableStateOf(Offset.Zero) }
    val touchX by animateFloatAsState(if (animationActive) touch.x else 0f,
        spring(dampingRatio = .85f, stiffness = 90f), label = "tapTouchX")
    val touchY by animateFloatAsState(if (animationActive) touch.y else 0f,
        spring(dampingRatio = .85f, stiffness = 90f), label = "tapTouchY")
    LaunchedEffect(animationActive, contactless) {
        touch = Offset.Zero
        if (animationActive && contactless) {
            while (true) {
                clock.snapTo(0f)
                clock.animateTo(1f, tween(5600, easing = LinearEasing))
            }
        }
    }
    val time = if (animationActive && contactless) clock.value else .55f
    val pose = tapCardPose(time)
    val depth = tapDepthMotion(if (animationActive && contactless) time else 0f)
    val driftX = if (animationActive && contactless) depth.x else 0f
    val driftY = if (animationActive && contactless) depth.y else 0f
    val parallaxX = driftX + touchX * 1.5f
    val parallaxY = driftY + touchY * 1.5f
    val light = .55f + depth.glow * .45f
    val wave = if (animationActive && contactless) {
        rememberInfiniteTransition(label = "tapNfcWaves").animateFloat(0f, 1f,
            infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "tapWavePhase").value
    } else .4f
    BoxWithConstraints(modifier.pointerInput(animationActive, contactless) {
        if (animationActive && contactless) {
            detectDragGestures(
                onDragEnd = { touch = Offset.Zero },
                onDragCancel = { touch = Offset.Zero }
            ) { change, drag ->
                change.consume()
                touch = Offset((touch.x + drag.x / size.width * 3f).coerceIn(-1f, 1f),
                    (touch.y + drag.y / size.height * 3f).coerceIn(-1f, 1f))
            }
        }
    }) {
        val unit = maxWidth / 720f
        Canvas(Modifier.fillMaxSize()) {
            val s = size.width / 720f
            val center = Offset((350f - parallaxX * 16f) * s, (230f - parallaxY * 9f) * s)
            drawCircle(Brush.radialGradient(listOf(
                Color(0xFFFF776F).copy(alpha = (.10f + .15f * pose.proximity) * light),
                Color(0xFFFFC5BF).copy(alpha = .08f * light), Color.Transparent),
                center, 330f * s), 330f * s, center)
        }
        Image(painterResource(R.drawable.tap_shadow), null,
            Modifier.offset(x = unit * 34f, y = unit * 358f).size(unit * 648f, unit * 136f)
                .graphicsLayer {
                    translationX = -parallaxX * unit.toPx() * 7f
                    translationY = parallaxY * unit.toPx() * 3f
                    scaleX = .95f + pose.proximity * .05f
                    alpha = .65f + .35f * pose.proximity
                },
            contentScale = ContentScale.FillBounds)
        Image(painterResource(R.drawable.tap_platform), null,
            Modifier.offset(x = unit, y = unit * 141f).size(unit * 718f, unit * 359f)
                .graphicsLayer {
                    translationX = -parallaxX * unit.toPx() * 5f
                    translationY = -parallaxY * unit.toPx() * 2f
                    rotationZ = -parallaxX * .5f
                },
            contentScale = ContentScale.Fit)
        Canvas(Modifier.fillMaxSize()) {
            val scale = size.width / 720f
            val center = Offset((360f - parallaxX * 5f) * scale, (300f - parallaxY * 2f) * scale)
            val red = Color(0xFFEF4139)
            val pool = Offset(center.x, center.y + 45f * scale)
            scaleDraw(1f, .32f, pool) {
                drawCircle(Brush.radialGradient(listOf(
                    red.copy(alpha = (.12f + pose.proximity * .25f) * light),
                    red.copy(alpha = .06f * light), Color.Transparent), pool, 250f * scale),
                    250f * scale, pool)
                repeat(2) { index ->
                    val progress = (wave + index * .5f) % 1f
                    drawCircle(red.copy(alpha = sin(PI * progress).toFloat() * .24f * pose.proximity),
                        (75f + progress * 170f) * scale, pool, style = Stroke(2f * scale))
                }
            }
            repeat(3) { index ->
                val progress = (wave + index / 3f) % 1f
                drawCircle(red.copy(alpha = sin(PI * progress).toFloat() * (.05f + .16f * pose.proximity)),
                    (55f + progress * 170f) * scale, center, style = Stroke(2f * scale))
            }
            repeat(8) { index ->
                val progress = (wave + index / 8f) % 1f
                val angle = index * 2.39996f
                val position = Offset(center.x + (cos(angle) * 170f + parallaxX * 10f) * scale,
                    center.y + (35f - progress * 245f) * scale)
                drawCircle(Brush.radialGradient(listOf(
                    red.copy(alpha = sin(PI * progress).toFloat() * .30f * pose.proximity),
                    Color.Transparent), position, 7f * scale), 7f * scale, position)
            }
        }
        // Full original card layer at (-202, 149), with its baked-in perspective retained.
        Box(Modifier.fillMaxSize().clipToBounds()) {
            Image(painterResource(R.drawable.tap_card_full), null,
                Modifier.offset(x = unit * -202f).size(unit * 632f, unit * 484f).graphicsLayer {
                    translationX = unit.toPx() * (pose.x + parallaxX * 20f * pose.proximity)
                    translationY = unit.toPx() * (pose.y + parallaxY * 9f * pose.proximity)
                    rotationZ = pose.rotation + parallaxX * 1.8f * pose.proximity
                    rotationX = (5f + parallaxY * 4f) * pose.proximity
                    rotationY = -parallaxX * 6f * pose.proximity
                    cameraDistance = 24f * density
                    scaleX = 1f + depth.glow * .012f * pose.proximity
                    scaleY = scaleX
                    compositingStrategy = CompositingStrategy.Offscreen
                }.drawWithContent {
                    drawContent()
                    // SrcAtop keeps the reflection inside the original transparent card artwork.
                    val x = size.width * (-.5f + time * 2f) + touchX * size.width * .08f
                    drawRect(Brush.linearGradient(listOf(Color.Transparent,
                        Color.White.copy(alpha = .13f * pose.proximity), Color.Transparent),
                        Offset(x - size.width * .22f, 0f), Offset(x + size.width * .22f, size.height)),
                        blendMode = BlendMode.SrcAtop)
                }, contentScale = ContentScale.Fit)
        }
    }
}

internal data class TapDepthMotion(val x: Float, val y: Float, val glow: Float)

internal fun tapDepthMotion(time: Float): TapDepthMotion {
    val angle = (time.coerceIn(0f, 1f) % 1f) * 2.0 * PI
    return TapDepthMotion(sin(angle).toFloat(), sin(angle * 2.0).toFloat(),
        ((1.0 - cos(angle * 2.0)) / 2.0).toFloat())
}

internal data class TapCardPose(val x: Float, val y: Float, val rotation: Float,
    val proximity: Float)

internal fun tapCardPose(time: Float): TapCardPose {
    val t = time.coerceIn(0f, 1f)
    val approach = FastOutSlowInEasing.transform(((t - .14f) / .28f).coerceIn(0f, 1f))
    val departure = FastOutSlowInEasing.transform(((t - .76f) / .18f).coerceIn(0f, 1f))
    val proximity = approach * (1f - departure)
    return TapCardPose(x = -520f * (1f - proximity), y = 34f * (1f - proximity),
        rotation = 8f * (1f - proximity), proximity = proximity)
}

@Composable
private fun tapCaption(phase: PaymentPhase, showingQr: Boolean, qrOnly: Boolean): String = when (phase) {
    PaymentPhase.WaitingForCard -> stringResource(if (qrOnly) R.string.scan_qr_only
        else if (showingQr) R.string.present_card_or_qr else R.string.present_card)
    PaymentPhase.UseChip -> stringResource(R.string.insert_card)
    PaymentPhase.PresentAgain -> stringResource(R.string.present_again)
    PaymentPhase.UseOtherInterface -> stringResource(R.string.other_reader)
    PaymentPhase.UseMagReader -> stringResource(R.string.swipe_card)
    PaymentPhase.PinEntering -> stringResource(R.string.pin_terminal)
    PaymentPhase.Cancelling -> stringResource(R.string.payment_cancelling)
    PaymentPhase.Cancelled -> stringResource(R.string.payment_cancelled)
    PaymentPhase.Unknown -> stringResource(R.string.payment_unknown)
    else -> stringResource(R.string.payment_preparing)
}
