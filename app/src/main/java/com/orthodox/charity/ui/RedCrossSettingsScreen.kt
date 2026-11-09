package com.orthodox.charity.ui

import android.annotation.SuppressLint
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import com.orthodox.charity.R
import com.orthodox.charity.settings.DonationSettings
import com.orthodox.charity.settings.RedCrossCard
import com.orthodox.charity.settings.moveRedCrossCard
import com.orthodox.charity.settings.displayTitle
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
internal fun RedCrossSettingsDialog(
    settings: DonationSettings,
    onSave: (DonationSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales.toLanguageTags()
    var cards by remember(settings, language) {
        mutableStateOf(settings.redCrossCards.map { it.copy(title = it.displayTitle(context)) })
    }
    var error by remember { mutableStateOf<String?>(null) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOriginIndex by remember { mutableStateOf(0) }
    var dragTargetIndex by remember { mutableStateOf(0) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragViewportY by remember { mutableStateOf(0f) }
    var dragFinishing by remember { mutableStateOf(false) }
    var dragFollowingFinger by remember { mutableStateOf(false) }
    val dropPosition = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var scrollToAdded by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    BoxWithConstraints(Modifier.fillMaxSize()
        .background(Color.Black.copy(alpha = 0.5f)).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null, onClick = onDismiss)) {
        val unit = maxWidth / 720f
        val vertical = maxHeight / 1280f
        val stepPx = with(LocalDensity.current) { (vertical * 176f).toPx() }
        val corner = RoundedCornerShape(unit * 30f)
        val density = LocalDensity.current
        val edgePx = with(density) { 48.dp.toPx() }

        val finishDrag: (Boolean) -> Unit = { commit ->
            if (draggingId != null && !dragFinishing) {
                dragFinishing = true
                val destination = if (commit) dragTargetIndex else dragOriginIndex
                scope.launch {
                    dropPosition.snapTo(Offset(dragOffset.x,
                        dragOriginIndex * stepPx + dragOffset.y))
                    dragFollowingFinger = false
                    dragTargetIndex = destination
                    dropPosition.animateTo(Offset(0f, destination * stepPx), spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow))
                    cards = moveRedCrossCard(cards, dragOriginIndex, destination)
                    draggingId = null
                    dragFinishing = false
                }
            }
        }

        LaunchedEffect(draggingId, dragFinishing) {
            while (draggingId != null && !dragFinishing) {
                val viewport = scrollState.viewportSize
                val scrollSpeed = when {
                    viewport <= 0 -> 0f
                    dragViewportY < edgePx -> -((edgePx - dragViewportY) / edgePx).coerceIn(0f, 1f) * 12f
                    dragViewportY > viewport - edgePx ->
                        ((dragViewportY - viewport + edgePx) / edgePx).coerceIn(0f, 1f) * 12f
                    else -> 0f
                }
                if (scrollSpeed != 0f) {
                    val scrolled = scrollState.scrollBy(scrollSpeed)
                    dragOffset += Offset(0f, scrolled)
                    dragTargetIndex = (dragOriginIndex + dragOffset.y / stepPx)
                        .roundToInt().coerceIn(0, cards.lastIndex)
                }
                delay(16)
            }
        }

        LaunchedEffect(cards.size) {
            if (scrollToAdded) {
                delay(30)
                val cardsBottom = with(density) {
                    (vertical * (cards.size * 160f + (cards.size - 1) * 16f)).toPx()
                }
                scrollState.animateScrollTo((cardsBottom - scrollState.viewportSize)
                    .roundToInt().coerceIn(0, scrollState.maxValue))
                scrollToAdded = false
            }
        }

        Column(Modifier.offset(x = unit * 32f, y = vertical * 64f)
            .width(maxWidth - unit * 64f).height(maxHeight - vertical * 128f)
            .clip(corner).background(Color.White).clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null) { }) {
            Box(Modifier.fillMaxWidth().height(vertical * 171f)) {
                Box(Modifier.align(Alignment.TopCenter).offset(y = vertical * 9.5f)
                    .size(unit * 480f, vertical * 80f), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.settings_title),
                        fontSize = (unit.value * 40f).sp, fontWeight = FontWeight.Bold,
                        color = Color.Black, textAlign = TextAlign.Center,
                        maxLines = 1, softWrap = false)
                }
                Box(Modifier.align(Alignment.TopCenter).offset(y = vertical * 85f)
                    .size(unit * 362f, vertical * 64f), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.red_cross_reorder_hint),
                        fontSize = (unit.value * 24f).sp, lineHeight = (unit.value * 26f).sp,
                        fontWeight = FontWeight.Normal, color = Color.Black, textAlign = TextAlign.Center)
                }
                Image(painterResource(R.drawable.red_cross_settings_close_v2), stringResource(R.string.close),
                    Modifier.align(Alignment.TopEnd)
                        .padding(end = unit * 16f, top = vertical * 16f)
                        .size(unit * 56f).clip(CircleShape).clickable(onClick = onDismiss))
            }

            Column(Modifier.weight(1f).fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = unit * 32f),
                verticalArrangement = Arrangement.spacedBy(vertical * 16f)) {
                Box(Modifier.fillMaxWidth().height(vertical *
                    (cards.size * 160f + (cards.size - 1).coerceAtLeast(0) * 16f))) {
                    cards.forEachIndexed { index, card ->
                        key(card.id) {
                            val lifted = draggingId == card.id
                            val slot = if (draggingId == null) index else
                                redCrossDragSlot(index, dragOriginIndex, dragTargetIndex)
                            val rowY by animateFloatAsState(slot * stepPx,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow), label = "cardPosition")
                            val scale by animateFloatAsState(if (lifted) 1.025f else 1f,
                                label = "cardLift")
                            RedCrossSettingsCard(
                                card = card, unit = unit, vertical = vertical,
                                modifier = Modifier.zIndex(if (lifted) 1f else 0f).graphicsLayer {
                                    translationX = if (lifted) {
                                        if (dragFollowingFinger) dragOffset.x else dropPosition.value.x
                                    } else 0f
                                    translationY = if (lifted) {
                                        if (dragFollowingFinger) dragOriginIndex * stepPx + dragOffset.y
                                        else dropPosition.value.y
                                    } else rowY
                                    scaleX = scale
                                    scaleY = scale
                                }.pointerInput(card.id, stepPx) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { position ->
                                            if (draggingId == null) {
                                                dragOriginIndex = cards.indexOfFirst { it.id == card.id }
                                                dragTargetIndex = dragOriginIndex
                                                dragOffset = Offset.Zero
                                                dragViewportY = dragOriginIndex * stepPx - scrollState.value + position.y
                                                dragFollowingFinger = true
                                                draggingId = card.id
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        },
                                        onDragEnd = { if (draggingId == card.id) finishDrag(true) },
                                        onDragCancel = { if (draggingId == card.id) finishDrag(false) }
                                    ) { change, drag ->
                                        if (draggingId == card.id && !dragFinishing) {
                                            change.consume()
                                            dragOffset += drag
                                            dragViewportY += drag.y
                                            dragTargetIndex = (dragOriginIndex + dragOffset.y / stepPx)
                                                .roundToInt().coerceIn(0, cards.lastIndex)
                                        }
                                    }
                                }.shadow(if (lifted) 8.dp else unit * 4f, corner, clip = false),
                                onTitleChange = { title ->
                                    cards = cards.map { if (it.id == card.id)
                                        it.copy(title = title.take(80), usesDefaultTitle = false) else it }
                                    error = null
                                },
                                onAmountChange = { amount ->
                                    cards = cards.map { if (it.id == card.id) it.copy(amount = normalizeAmountInput(amount)) else it }
                                    error = null
                                },
                                onDelete = {
                                    if (!card.isCustomAmount && draggingId == null) {
                                        cards = cards.filterNot { it.id == card.id }
                                        error = null
                                    }
                                }
                            )
                        }
                    }
                }

                Box(Modifier.fillMaxWidth().height(vertical * 160f)
                    .clip(CircleShape).background(Color(0xFFF5F5F5))
                    .clickable(enabled = draggingId == null) {
                        cards = cards + RedCrossCard(UUID.randomUUID().toString(), "", "")
                        scrollToAdded = true
                        error = null
                    }, contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(vertical * 24f)) {
                        val addColor = Color(0xFFB9B9B9)
                        Image(painterResource(R.drawable.red_cross_settings_add_v2), null,
                            Modifier.size(unit * 64f))
                        Text(stringResource(R.string.add), color = addColor,
                            fontSize = (unit.value * 24f).sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (error != null) Text(error.orEmpty(), Modifier.fillMaxWidth()
                .padding(horizontal = unit * 32f), color = RedCrossRed,
                fontSize = (unit.value * 20f).sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(vertical * 32f))
            Box(Modifier.fillMaxWidth().padding(horizontal = unit * 32f)
                .height(vertical * 112f).shadow(unit * 4f, CircleShape).background(RedCrossRed)
                .clickable(enabled = draggingId == null) {
                    when {
                        cards.isEmpty() -> error = context.getString(R.string.card_required)
                        cards.any { it.title.trim().isEmpty() } -> error = context.getString(R.string.enter_name)
                        cards.any { parseDonationAmount(it.amount) == null } ->
                            error = context.getString(R.string.amount_invalid)
                        else -> {
                            val saved = cards.map { it.copy(title = it.title.trim()) }
                            onSave(settings.copy(redCrossCards = saved,
                                customDefaultAmount = saved.firstOrNull { it.isCustomAmount }?.amount
                                    ?: settings.customDefaultAmount))
                            onDismiss()
                        }
                    }
                }, contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.save), color = Color.White,
                    fontSize = (unit.value * 32f).sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(vertical * 16f))
        }
    }
}

internal fun redCrossDragSlot(index: Int, from: Int, to: Int): Int = when {
    index == from -> to
    from < to && index in (from + 1)..to -> index - 1
    to < from && index in to until from -> index + 1
    else -> index
}

@Composable
private fun RedCrossSettingsCard(
    card: RedCrossCard,
    unit: Dp,
    vertical: Dp,
    modifier: Modifier,
    onTitleChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    val corner = RoundedCornerShape(unit * 30f)
    Row(modifier.fillMaxWidth().height(vertical * 160f)
        .clip(corner)
        .background(Brush.verticalGradient(listOf(Color(0xFFE5453C), Color(0xFF8E2012))))
        .padding(horizontal = unit * 16f, vertical = vertical * 16f),
        horizontalArrangement = Arrangement.spacedBy(unit * 16f)) {
        Column(Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(vertical * 16f)) {
            RedCrossSettingsField(card.title, stringResource(R.string.enter_name), onTitleChange,
                unit, vertical, numeric = false)
            RedCrossSettingsField(card.amount, stringResource(R.string.enter_amount), onAmountChange,
                unit, vertical, numeric = true)
        }
        if (!card.isCustomAmount) {
            Box(Modifier.width(unit * 88f).fillMaxHeight().clip(CircleShape)
                .background(Color.White).clickable(onClick = onDelete),
                contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.red_cross_settings_delete_v2), stringResource(R.string.delete),
                    Modifier.width(unit * 26.667f).height(unit * 27.333f))
            }
        }
    }
}

@Composable
private fun RedCrossSettingsField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    unit: Dp,
    vertical: Dp,
    numeric: Boolean
) {
    Box(Modifier.fillMaxWidth().height(vertical * 56f)
        .clip(RoundedCornerShape(unit * 30f)).background(Color.White)
        .padding(horizontal = unit * 32f), contentAlignment = Alignment.CenterStart) {
        if (numeric) {
            BasicTextField(value, onValueChange, Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = SettingsAmountTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(color = Color.Black, fontFamily = LocalTextStyle.current.fontFamily, fontWeight = FontWeight.Normal,
                    fontSize = (unit.value * 24f).sp),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) Text(placeholder, color = Color(0xFFB9B9B9),
                            fontSize = (unit.value * 24f).sp, fontWeight = FontWeight.Normal)
                        inner()
                    }
                })
        } else {
            BasicTextField(value, onValueChange, Modifier.fillMaxWidth(), singleLine = true,
                textStyle = TextStyle(color = Color.Black, fontFamily = LocalTextStyle.current.fontFamily, fontWeight = FontWeight.Normal,
                    fontSize = (unit.value * 24f).sp),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) Text(placeholder, color = Color(0xFFB9B9B9),
                            fontSize = (unit.value * 24f).sp, fontWeight = FontWeight.Normal)
                        inner()
                    }
                })
        }
    }
}

internal object SettingsAmountTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val visible = formatAmountGroups(raw).let { if (it.isEmpty()) it else "$it ֏" }
        return TransformedText(AnnotatedString(visible), object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val target = offset.coerceIn(0, raw.length)
                if (target == 0) return 0
                var digits = 0
                visible.forEachIndexed { index, char ->
                    if (char.isDigit() && ++digits == target) return index + 1
                }
                return visible.length
            }

            override fun transformedToOriginal(offset: Int): Int = visible
                .take(offset.coerceIn(0, visible.length))
                .count(Char::isDigit).coerceIn(0, raw.length)
        })
    }
}
