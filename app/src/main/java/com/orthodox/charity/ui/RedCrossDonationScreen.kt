package com.orthodox.charity.ui

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orthodox.charity.R
import com.orthodox.charity.payment.AppPaymentResult
import com.orthodox.charity.settings.DonationSettings
import com.orthodox.charity.settings.displayTitle
import java.math.BigDecimal
import kotlinx.coroutines.delay

internal val RedCrossRed = Color(0xFFB42F1E)

private data class RedCrossPage(val title: String, val subtitle: String, val amount: String?, val custom: Boolean)

@Composable
internal fun RedCrossDonationApp(
    paymentResult: AppPaymentResult?,
    onClearResult: () -> Unit,
    onPayment: (BigDecimal) -> Unit,
    customAmountValue: String,
    onCustomAmountChange: (String) -> Unit,
    paymentInProgress: Boolean,
    settings: DonationSettings,
    showSettingsPinDialog: Boolean,
    showSettingsDialog: Boolean,
    showSettingsQuickPanel: Boolean,
    onHiddenSettingsTripleTap: () -> Unit,
    onHiddenExitTripleTap: () -> Unit,
    onDismissSettingsQuickPanel: () -> Unit,
    onOpenSettingsFromQuickPanel: () -> Unit,
    onDismissPinDialog: () -> Unit,
    onPinSuccess: () -> Unit,
    onDismissSettings: () -> Unit,
    onSaveSettings: (DonationSettings) -> Unit
) {
    var touchActive by remember { mutableStateOf(false) }
    var interactionVersion by remember { mutableIntStateOf(0) }
    val quickPanelVisibility = remember { MutableTransitionState(false) }
    quickPanelVisibility.targetState = showSettingsQuickPanel
    LaunchedEffect(showSettingsQuickPanel, touchActive, interactionVersion) {
        if (showSettingsQuickPanel && !touchActive) {
            delay(20_000)
            onDismissSettingsQuickPanel()
        }
    }
    Box(Modifier.fillMaxSize().background(Color.White).pointerInput(Unit) {
        try {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pressed = event.changes.any { it.pressed }
                    if (pressed && !touchActive) interactionVersion++
                    touchActive = pressed
                }
            }
        } finally { touchActive = false }
    }) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screenHeight = maxHeight
            val screenWidth = maxWidth
            val unit = screenWidth / 720f
            val vertical = screenHeight / 1280f
            RedCrossHeader(screenWidth, screenHeight)
            val supportIntro = stringResource(R.string.support_intro)
            val supportChangesLives = stringResource(R.string.support_changes_lives)
            Text(buildAnnotatedString {
                withStyle(SpanStyle(color = Color.Black)) { append(supportIntro) }
                withStyle(SpanStyle(color = RedCrossRed)) { append(supportChangesLives) }
            }, Modifier.offset(x = unit * 32f, y = vertical * 238f)
                .size(unit * 415f, vertical * 92f),
                fontWeight = FontWeight.Bold, fontSize = (unit.value * 40f).sp,
                lineHeight = (unit.value * 46f).sp)
            Text(stringResource(R.string.help_needed),
                Modifier.offset(x = unit * 32f, y = vertical * 344f)
                    .size(unit * 381f, vertical * 85f),
                fontSize = (unit.value * 32f).sp, lineHeight = (unit.value * 36f).sp,
                color = Color.Black)
            val panelShape = RoundedCornerShape(topStart = unit * 60f, topEnd = unit * 60f)
            Box(Modifier.offset(y = vertical * 561f).fillMaxWidth()
                .height(vertical * 719f)
                .shadow(unit * 20f, panelShape, clip = false)
                .clip(panelShape)) {
                Image(painterResource(R.drawable.red_cross_home_photo_v2), null,
                    Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
                        .offset(x = unit * -3f, y = vertical * -561f)
                        .requiredSize(unit * 723f, vertical * 1323.5f)
                        // shortcut: Android < 12 keeps translucency only; add a bitmap fallback if those terminals need blur.
                        .blur(unit * 10f), contentScale = ContentScale.Crop,
                    alignment = Alignment.TopEnd)
                Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.5f)))
            }
            Box(Modifier.align(Alignment.TopCenter).offset(y = vertical * 577f)) {
                RedCrossCarousel(settings, customAmountValue, onCustomAmountChange,
                    paymentInProgress, onPayment,
                    vertical * 343f, unit, vertical,
                    autoAdvanceAllowed = !touchActive && !showSettingsPinDialog &&
                        !showSettingsDialog && !showSettingsQuickPanel && paymentResult == null,
                    interactionVersion = interactionVersion)
            }
            Box(Modifier.offset(y = vertical * 1104f).fillMaxWidth()
                .height(vertical * 176f).clip(panelShape)
                .background(Color.White.copy(alpha = 0.7f)))
            val icons = listOf(R.drawable.red_cross_heart_v2, R.drawable.red_cross_family_v2,
                R.drawable.red_cross_shield_v2)
            val labels = listOf(stringResource(R.string.humanitarian_help),
                stringResource(R.string.support_people_in_need), stringResource(R.string.protection_programs))
            val x = listOf(53f, 308f, 552f)
            icons.forEachIndexed { index, icon ->
                Image(painterResource(icon), null,
                    Modifier.offset(x = unit * x[index], y = vertical * 1117f)
                        .size(unit * 104f), contentScale = ContentScale.FillBounds)
                Text(labels[index], Modifier.offset(
                    x = unit * listOf(32f, 241f, 520f)[index],
                    y = vertical * 1117f + unit * 108f)
                    .size(unit * listOf(146f, 237f, 168f)[index], vertical * 48f),
                    color = Color.Black, fontSize = (unit.value * 16f).sp,
                    lineHeight = (unit.value * 18f).sp, textAlign = TextAlign.Center)
            }
            if (quickPanelVisibility.currentState || quickPanelVisibility.targetState || !quickPanelVisibility.isIdle) {
                Box(Modifier.fillMaxSize().clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null, onClick = onDismissSettingsQuickPanel)) {
                    AnimatedVisibility(visibleState = quickPanelVisibility,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        enter = slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it } +
                            fadeIn(tween(260)),
                        exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } +
                            fadeOut(tween(180))) {
                        Box(Modifier.fillMaxWidth()
                            .height(vertical * 160f)
                            .clip(RoundedCornerShape(topStart = unit * 30f, topEnd = unit * 30f))
                            .background(Color.Black.copy(alpha = 0.5f)).clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null) { }) {
                            Image(painterResource(R.drawable.red_cross_quick_settings),
                                stringResource(R.string.settings_title),
                                Modifier.align(Alignment.CenterStart).padding(start = unit * 32f)
                                    .size(unit * 96f).clip(CircleShape)
                                    .clickable(enabled = showSettingsQuickPanel && !paymentInProgress,
                                        onClick = onOpenSettingsFromQuickPanel))
                            Image(painterResource(R.drawable.red_cross_quick_exit),
                                stringResource(R.string.exit),
                                Modifier.align(Alignment.CenterEnd).padding(end = unit * 32f)
                                    .size(unit * 96f).clip(CircleShape)
                                    .clickable(enabled = showSettingsQuickPanel && !paymentInProgress,
                                        onClick = onHiddenExitTripleTap))
                        }
                    }
                }
            }
        }

        if (quickPanelVisibility.isIdle && !quickPanelVisibility.targetState) {
            HiddenSettingsHotspot(Modifier.align(Alignment.BottomStart).size(96.dp),
                enabled = !paymentInProgress, onTripleTap = onHiddenSettingsTripleTap)
        }
        if (showSettingsPinDialog) SettingsPinDialog(onPinSuccess, onDismissPinDialog)
        if (showSettingsDialog) SettingsDialog(settings, onSaveSettings, onDismissSettings)
        paymentResult?.let { RedCrossResultDialog(it, onClearResult) }
    }
}

@Composable
private fun RedCrossHeader(screenWidth: androidx.compose.ui.unit.Dp,
                           screenHeight: androidx.compose.ui.unit.Dp) {
    val unit = screenWidth / 720f
    val vertical = screenHeight / 1280f
    Box(Modifier.fillMaxSize().clipToBounds()) {
        Image(painterResource(R.drawable.red_cross_home_photo_v2), null,
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(x = unit * -3f)
                .requiredSize(unit * 723f, vertical * 1323.5f),
            contentScale = ContentScale.Crop, alignment = Alignment.TopEnd)
        Image(painterResource(R.drawable.red_cross_home_glow), null,
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(x = unit * -202f, y = vertical * 62f)
                .requiredSize(unit * 806f, vertical * 542f),
            contentScale = ContentScale.FillBounds)
        Image(painterResource(R.drawable.red_cross_logo_v2),
            contentDescription = stringResource(R.string.red_cross_name),
            modifier = Modifier.offset(x = unit * 32f, y = vertical * 64f)
                .size(unit * 160f), contentScale = ContentScale.Fit)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RedCrossCarousel(
    settings: DonationSettings,
    customAmount: String,
    onAmountChange: (String) -> Unit,
    paymentInProgress: Boolean,
    onPayment: (BigDecimal) -> Unit,
    cardHeight: androidx.compose.ui.unit.Dp,
    unit: androidx.compose.ui.unit.Dp,
    vertical: androidx.compose.ui.unit.Dp,
    autoAdvanceAllowed: Boolean,
    interactionVersion: Int
) {
    val context = LocalContext.current
    val customSubtitle = stringResource(R.string.enter_any_amount)
    val pages = settings.redCrossCards.map { card ->
        RedCrossPage(card.displayTitle(context),
            if (card.isCustomAmount) customSubtitle else "",
            if (card.isCustomAmount) null else card.amount, card.isCustomAmount)
    }
    if (pages.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val screenResumed = isScreenResumed()
    var amountEditing by remember { mutableStateOf(false) }
    LaunchedEffect(pages.size) {
        if (pagerState.currentPage >= pages.size) pagerState.scrollToPage(pages.lastIndex)
    }
    LaunchedEffect(pages.size, paymentInProgress, screenResumed,
        autoAdvanceAllowed, interactionVersion, amountEditing) {
        if (!screenResumed || paymentInProgress || pages.size < 2 ||
            !autoAdvanceAllowed || amountEditing) return@LaunchedEffect
        while (true) {
            delay(30_000)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % pages.size)
            }
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(pagerState, Modifier.fillMaxWidth().height(cardHeight)) { page ->
            val item = pages[page]
            RedCrossAmountCard(item, if (item.custom) customAmount else item.amount.orEmpty(),
                onAmountChange, unit, vertical, defaultAmount = settings.customDefaultAmount,
                inputEnabled = page == pagerState.currentPage && !paymentInProgress,
                onEditingChanged = { amountEditing = it })
        }
        Spacer(Modifier.height(vertical * 16f))
        Row(horizontalArrangement = Arrangement.spacedBy(unit * 16f)) {
            repeat(pages.size) { index ->
                Box(Modifier.size(unit * 24f).shadow(unit * 4f, CircleShape)
                    .background(if (index == pagerState.currentPage) RedCrossRed else Color.White, CircleShape))
            }
        }
        Spacer(Modifier.height(vertical * 16f))
        Box(Modifier.padding(horizontal = unit * 32f).fillMaxWidth()
            .height(vertical * 112f)
            .shadow(unit * 4f, CircleShape)
            .background(RedCrossRed).clickable(
                enabled = !paymentInProgress && !pagerState.isScrollInProgress) {
                val item = pages[pagerState.currentPage]
                parseDonationAmount(if (item.custom) customAmount else item.amount.orEmpty())
                    ?.let(onPayment)
            }, contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.donate), color = Color.White, fontWeight = FontWeight.Bold,
                fontSize = (unit.value * 32f).sp)
        }
    }
}

@Composable
private fun RedCrossAmountCard(
    item: RedCrossPage,
    amount: String,
    onAmountChange: (String) -> Unit,
    unit: androidx.compose.ui.unit.Dp,
    vertical: androidx.compose.ui.unit.Dp,
    defaultAmount: String,
    inputEnabled: Boolean,
    onEditingChanged: (Boolean) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var inputFocused by remember { mutableStateOf(false) }
    var keyboardWasVisible by remember { mutableStateOf(false) }
    val amountStyle = TextStyle(color = Color.Black, fontFamily = LocalTextStyle.current.fontFamily,
        fontWeight = FontWeight.Bold, fontSize = (unit.value * 64f).sp,
        textAlign = TextAlign.End)
    val textMeasurer = rememberTextMeasurer()
    val display = formatAmountGroups(amount).ifBlank { "0" }
    val amountWidth = with(LocalDensity.current) {
        textMeasurer.measure(AnnotatedString(display), amountStyle, softWrap = false).size.width.toDp()
    }

    LaunchedEffect(inputFocused, keyboardVisible, inputEnabled) {
        when {
            !inputFocused -> keyboardWasVisible = false
            !inputEnabled -> focusManager.clearFocus(force = true)
            keyboardVisible -> keyboardWasVisible = true
            keyboardWasVisible -> focusManager.clearFocus(force = true)
        }
    }

    Box(Modifier.fillMaxSize().padding(horizontal = unit * 32f)
        .shadow(unit * 10f, RoundedCornerShape(unit * 60f), clip = false)
        .clip(RoundedCornerShape(unit * 60f))
        .background(Brush.verticalGradient(listOf(Color(0xFFE5453C), Color(0xFF8E2012))))) {
        Text(item.title, Modifier.fillMaxWidth().offset(y = vertical * 32f)
            .padding(horizontal = unit * 25f), fontWeight = FontWeight.Bold,
            fontSize = (unit.value * 40f).sp, lineHeight = (unit.value * 43f).sp,
            color = Color.White, textAlign = TextAlign.Center)
        if (item.custom) Text(item.subtitle, Modifier.fillMaxWidth()
            .offset(y = vertical * 108f), fontSize = (unit.value * 32f).sp,
            color = Color.White, textAlign = TextAlign.Center)
        Box(Modifier.offset(x = unit * 32f, y = vertical * 179f)
            .size(unit * 592f, vertical * 100f)
            .then(if (item.custom) Modifier
                .shadow(unit * 4f, RoundedCornerShape(unit * 30f))
                .background(Color.White).clickable(
                    enabled = inputEnabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    focusRequester.requestFocus()
                    keyboard?.show()
                } else Modifier),
            contentAlignment = Alignment.Center) {
            if (item.custom) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center) {
                    BasicTextField(amount, { onAmountChange(normalizeAmountInput(it)) },
                        modifier = Modifier.width((amountWidth + 2.dp).coerceIn(unit * 36f, unit * 450f))
                            .focusRequester(focusRequester).onFocusChanged { focus ->
                                if (focus.isFocused && !inputFocused) onAmountChange("")
                                if (!focus.isFocused && inputFocused && parseDonationAmount(amount) == null) {
                                    onAmountChange(defaultAmount)
                                }
                                if (inputFocused != focus.isFocused) onEditingChanged(focus.isFocused)
                                inputFocused = focus.isFocused
                            },
                        enabled = inputEnabled,
                        singleLine = true,
                        visualTransformation = AmountThousandsVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            keyboard?.hide()
                            focusManager.clearFocus(force = true)
                        }),
                        textStyle = amountStyle,
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                if (amount.isEmpty()) Text("0", style = amountStyle)
                                inner()
                            }
                        })
                    Text(" ֏", fontWeight = FontWeight.Bold,
                        fontSize = (unit.value * 64f).sp, color = Color.Black)
                }
            } else Text("${formatAmountGroups(amount)} ֏", fontWeight = FontWeight.Bold,
                fontSize = (unit.value * 64f).sp, color = Color.White)
        }
    }
}

@Composable
private fun RedCrossResultDialog(result: AppPaymentResult, onDismiss: () -> Unit) {
    val success = result == AppPaymentResult.Success
    val unknown = result == AppPaymentResult.Unknown
    LaunchedEffect(result) {
        if (!unknown) {
            delay(10_000)
            onDismiss()
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White).clickable(onClick = onDismiss)) {
        Text(stringResource(R.string.donation_title), Modifier.align(Alignment.TopCenter).padding(top = 56.dp),
            color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        if (unknown) Text("!", Modifier.align(Alignment.Center),
            color = Color(0xFFE17279), fontSize = 120.sp)
        else Image(painterResource(if (success) R.drawable.red_cross_success
            else R.drawable.red_cross_failure), null,
            Modifier.align(Alignment.Center).size(
                maxWidth * (if (success) 260f / 720f else 400f / 720f),
                maxWidth * (if (success) 201f / 720f else 400f / 720f)),
            contentScale = ContentScale.FillBounds)
        Text(when (result) {
            AppPaymentResult.Success -> stringResource(R.string.approved)
            AppPaymentResult.Declined -> stringResource(R.string.declined)
            AppPaymentResult.Error -> stringResource(R.string.error)
            AppPaymentResult.Unknown -> stringResource(R.string.unknown_status)
        },
            Modifier.align(Alignment.BottomCenter).padding(bottom = 54.dp),
            color = Color.Black, fontWeight = FontWeight.Bold,
            fontSize = if (unknown) 18.sp else 27.sp, textAlign = TextAlign.Center)
    }
}
