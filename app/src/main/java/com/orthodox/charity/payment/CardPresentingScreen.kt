package com.orthodox.charity.payment

import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orthodox.charity.R
import com.orthodox.charity.ui.*
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.delay

@Composable
internal fun CardPresentingScreen(
    amountText: String,
    session: PaymentSession,
    animationActive: Boolean,
    onCancel: () -> Unit,
    onEnterPin: () -> Unit,
    onApprovalVisible: () -> Unit
) {
    val outcomeIcons = rememberPaymentOutcomeIcons()
    val approvalVisibleCallback = rememberUpdatedState(onApprovalVisible)
    val phase = session.phase
    val outcome = phase == PaymentPhase.Approved || phase == PaymentPhase.Declined || phase == PaymentPhase.Failed
    val resultLayout = outcome || phase == PaymentPhase.Processing || phase == PaymentPhase.ProcessingDelayed
    val tall = currentPosLayout().tall
    val qrLink = session.qrLink.takeIf { phase == PaymentPhase.WaitingForCard }
    val showingQr = qrLink != null
    val presenting = phase in setOf(PaymentPhase.WaitingForCard, PaymentPhase.UseChip,
        PaymentPhase.PresentAgain, PaymentPhase.UseOtherInterface, PaymentPhase.UseMagReader)
    val caption = when (phase) {
        PaymentPhase.Idle, PaymentPhase.Preparing -> stringResource(R.string.payment_preparing)
        PaymentPhase.WaitingForCard -> if (session.mixedReading)
            stringResource(R.string.present_card_or_qr) else stringResource(R.string.present_card)
        PaymentPhase.PinEntering -> stringResource(R.string.pin_terminal)
        PaymentPhase.UseChip -> stringResource(R.string.insert_card)
        PaymentPhase.PresentAgain -> stringResource(R.string.present_again)
        PaymentPhase.UseOtherInterface -> stringResource(R.string.other_reader)
        PaymentPhase.UseMagReader -> stringResource(R.string.swipe_card)
        PaymentPhase.Processing -> stringResource(R.string.payment_processing)
        PaymentPhase.ProcessingDelayed -> stringResource(R.string.payment_delayed)
        PaymentPhase.Approved -> stringResource(R.string.contribution_thanks)
        PaymentPhase.Declined, PaymentPhase.Failed -> stringResource(R.string.try_again)
        PaymentPhase.Unknown -> stringResource(R.string.payment_unknown)
        PaymentPhase.Cancelling -> stringResource(R.string.payment_cancelling)
        PaymentPhase.Cancelled -> stringResource(R.string.payment_cancelled)
    }

    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        // Scale coordinates from the 720×1600 and 480×480 reference frames.
        val width = maxWidth
        val height = maxHeight
        val presentingScale = width.value / if (tall) 720f else 480f
        val outcomeScale = minOf(width.value / 720f, height.value / 1000f)
        val scale = if (resultLayout) outcomeScale else presentingScale
        val targetTitleCenter = height * when {
            resultLayout -> 268.5f / 1600f
            tall && showingQr -> 606.5f / 1600f
            tall -> 751.5f / 1600f
            showingQr -> 176.5f / 480f
            else -> 217.5f / 480f
        }
        val targetTitleHeight = ((if (resultLayout) 56 else if (tall) 52 else 28) * scale).dp
        val amountTop = height * when {
            tall && showingQr -> 651f / 1600f
            tall -> 796f / 1600f
            showingQr -> 199f / 480f
            else -> 240f / 480f
        }
        val targetAmountHeight = ((if (resultLayout) 110 else if (tall) 120 else 54) * scale).dp
        val targetAmountCenter = if (resultLayout) maxOf(height * (345f / 1600f),
            targetTitleCenter + targetTitleHeight / 2 + targetAmountHeight / 2 + 4.dp)
            else amountTop + targetAmountHeight / 2
        val targetFooterHeight = if (resultLayout) minOf((140 * scale).dp, height * 0.13f)
            else ((if (tall) 112 else 56) * scale).dp
        val targetFooterCenter = if (resultLayout) minOf(height * (1521.5f / 1600f),
            height - targetFooterHeight / 2 - 4.dp) else height * if (tall) {
            if (showingQr) 1491.5f / 1600f else 1521.5f / 1600f
        } else 440f / 480f
        val titleCenter = animateDpAsState(targetTitleCenter,
            tween(700, easing = FastOutSlowInEasing), label = "payment_title_position")
        val titleHeight = maxOf((56 * outcomeScale).dp, ((if (tall) 52 else 28) * presentingScale).dp)
        val amountCenter = animateDpAsState(targetAmountCenter,
            tween(700, easing = FastOutSlowInEasing), label = "payment_amount_position")
        val amountHeight = maxOf((110 * outcomeScale).dp, ((if (tall) 120 else 54) * presentingScale).dp)
        val footerHeight = maxOf(minOf((140 * outcomeScale).dp, height * 0.13f),
            ((if (tall) 112 else 56) * presentingScale).dp)
        val footerCenter = animateDpAsState(targetFooterCenter,
            tween(700, easing = FastOutSlowInEasing), label = "payment_footer_position")
        val titleFont = animateFloatAsState((if (resultLayout || tall) 40 else 20) * scale,
            tween(700, easing = FastOutSlowInEasing), label = "payment_title_font")
        val amountFont = animateFloatAsState((if (resultLayout || tall) 96 else 42) * scale,
            tween(700, easing = FastOutSlowInEasing), label = "payment_amount_font")
        val footerFont = animateFloatAsState((if (resultLayout || tall) 44 else 24) * scale,
            tween(700, easing = FastOutSlowInEasing), label = "payment_footer_font")

        val baseTitleFont = maxOf(40 * outcomeScale, (if (tall) 40 else 20) * presentingScale)
        val baseAmountFont = maxOf(96 * outcomeScale, (if (tall) 96 else 42) * presentingScale)
        val baseFooterFont = maxOf(44 * outcomeScale, (if (tall) 44 else 24) * presentingScale)

        Image(painterResource(R.drawable.card_presenting_background), null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())

        // Decorations and the QR's module pulse leave its position fixed.
        if (presenting && animationActive) {
            PaymentTopWaves(tall, Modifier.fillMaxSize())
            PaymentCornerCard(width, height, tall)
        }

        Box(Modifier.fillMaxWidth().height(titleHeight).graphicsLayer {
            translationY = (titleCenter.value - titleHeight / 2).toPx()
            scaleX = titleFont.value / baseTitleFont
            scaleY = scaleX
        }, contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.donation_title_caps), fontFamily = CormorantFontFamily,
                fontWeight = FontWeight.Bold, fontSize = baseTitleFont.sp,
                color = Color(0xFF825B18), textAlign = TextAlign.Center)
        }
        Box(Modifier.fillMaxWidth().height(amountHeight).graphicsLayer {
            translationY = (amountCenter.value - amountHeight / 2).toPx()
            scaleX = amountFont.value / baseAmountFont
            scaleY = scaleX
        }, contentAlignment = Alignment.Center) {
            Text(amountText, fontFamily = TimesNewRomanFontFamily,
                fontSize = baseAmountFont.sp,
                color = Color.Black, textAlign = TextAlign.Center)
        }

        if (qrLink != null) {
            // Compact coordinates used to overlap the amount area (199 + 54 > 243).
            // Reserve 16 reference pixels below it, scaled with the 480px frame.
            val qrTop = if (tall) height * (779f / 1600f)
                else amountTop + targetAmountHeight + (16 * presentingScale).dp
            val requestedSize = width * if (tall) 604f / 720f else 173f / 480f
            val qrSize = minOf(requestedSize,
                (targetFooterCenter - targetFooterHeight / 2 - qrTop - 8.dp).coerceAtLeast(0.dp))
            Box(Modifier.fillMaxWidth().offset(y = qrTop), contentAlignment = Alignment.TopCenter) {
                PaymentQrContent(qrLink, qrSize, compact = !tall,
                    animationActive = animationActive)
            }
        }
        val centerY = animateDpAsState(height * if (resultLayout) 0.5f else 0.725f,
            tween(700, easing = FastOutSlowInEasing), label = "payment_status_position")
        val iconSize = minOf(width * (300f / 720f), height * 0.30f)
        Box(Modifier.fillMaxWidth().height(iconSize).graphicsLayer {
            translationY = (centerY.value - iconSize / 2).toPx()
        }, contentAlignment = Alignment.Center) {
            AnimatedVisibility(visible = !outcome && !presenting &&
                phase != PaymentPhase.Idle && phase != PaymentPhase.Cancelled && phase != PaymentPhase.PinEntering,
                enter = fadeIn(tween(250)), exit = fadeOut(tween(250))) {
                CircularProgressIndicator(modifier = Modifier.size(minOf(64.dp, height * 0.12f)),
                    color = GoldDark, strokeWidth = 5.dp)
            }
            AnimatedVisibility(visible = outcome,
                enter = fadeIn(tween(650, delayMillis = 180, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(200))) {
                PaymentOutcomeIcon(phase == PaymentPhase.Approved, iconSize, outcomeIcons)
                // Wait for the checkmark's fade-in to start on a visible screen.
                // Reading/PIN/processing and declined results cannot trigger audio.
                LaunchedEffect(phase, animationActive, outcomeIcons != null) {
                    if (phase == PaymentPhase.Approved && animationActive && outcomeIcons != null) {
                        delay(180)
                        withFrameNanos { }
                        approvalVisibleCallback.value()
                    }
                }
            }
            if (phase == PaymentPhase.PinEntering) {
                Button(onClick = onEnterPin, shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldDark)) {
                    Text(stringResource(R.string.enter_pin_button_caps), color = Color.White)
                }
            }
        }
        Box(Modifier.fillMaxWidth().offset(y = height * (1331.5f / 1600f) - targetTitleHeight / 2)
            .height(targetTitleHeight), contentAlignment = Alignment.Center) {
            AnimatedVisibility(visible = outcome,
                enter = fadeIn(tween(500, delayMillis = 250)),
                exit = fadeOut(tween(200))) {
                Text(if (phase == PaymentPhase.Approved) stringResource(R.string.approved_caps)
                    else if (phase == PaymentPhase.Failed) stringResource(R.string.error_caps) else stringResource(R.string.declined_caps),
                    fontFamily = CormorantFontFamily, fontWeight = FontWeight.Bold,
                    color = Color(0xFF825B18), fontSize = (40 * outcomeScale).sp)
            }
        }

        // Let the caption measure its full height; scaling a fixed-height text box
        // previously clipped wrapped lines before the layer could shrink them.
        Box(Modifier.fillMaxWidth().heightIn(min = footerHeight).graphicsLayer {
            scaleX = footerFont.value / baseFooterFont
            scaleY = scaleX
            val safeCenter = minOf(footerCenter.value.toPx(),
                height.toPx() - size.height * scaleY / 2 - 4.dp.toPx())
            translationY = safeCenter - size.height / 2
        }, contentAlignment = Alignment.Center) {
            Crossfade(targetState = caption, modifier = Modifier.fillMaxWidth(),
                animationSpec = tween(400), label = "payment_caption") { text ->
                val twoLineQrCaption = text == stringResource(R.string.present_card_or_qr)
                // Crossfade places its children at TopStart; center the caption's
                // narrower text area within a full-width wrapper for every phase.
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(text, fontFamily = AlegreyaFontFamily,
                        fontSize = baseFooterFont.sp,
                        textAlign = TextAlign.Center, color = Color(0xFF8F6630),
                        maxLines = if (twoLineQrCaption) 2 else 3,
                        softWrap = !twoLineQrCaption,
                        overflow = if (twoLineQrCaption) TextOverflow.Clip else TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(
                            if (tall && presenting && !twoLineQrCaption) 412f / 720f else 0.94f))
                }
            }
        }

        if (session.canCancel) {
            val inset = width * if (tall) 32f / 720f else 16f / 480f
            val iconSize = width * if (tall) 64f / 720f else 24f / 480f
            val touchSize = iconSize.coerceAtLeast(48.dp)
            Box(Modifier.align(Alignment.TopEnd)
                .offset(x = -inset + (touchSize - iconSize) / 2,
                    y = inset - (touchSize - iconSize) / 2)
                .size(touchSize)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() },
                    onClick = onCancel), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.card_presenting_close), stringResource(R.string.cancel_operation),
                    modifier = Modifier.size(iconSize), contentScale = ContentScale.Fit)
            }
        }
    }
}

internal fun formatDonationAmount(amount: BigDecimal): String {
    val rubles = amount.setScale(0, RoundingMode.DOWN).toPlainString()
    val grouped = rubles.reversed().chunked(3).joinToString(" ").reversed()
    return "$grouped ₽"
}
