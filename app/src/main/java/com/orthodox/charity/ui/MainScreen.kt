package com.orthodox.charity.ui

import androidx.compose.ui.res.stringResource
import android.os.SystemClock
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orthodox.charity.payment.AppPaymentResult
import com.orthodox.charity.payment.donationTotalWithFee
import com.orthodox.charity.payment.formatDonationAmount
import com.orthodox.charity.settings.DonationSettings
import java.math.BigDecimal
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.foundation.layout.offset

import com.orthodox.charity.R

private const val COMPACT_CAROUSEL_WIDTH_PX = 416
private val CarouselAmountFontSize = 40.sp

@Composable
fun OrthodoxCharityApp(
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
    val focusManager = LocalFocusManager.current
    val compact = currentPosLayout().compact
    LaunchedEffect(showSettingsPinDialog, showSettingsDialog, showSettingsQuickPanel, paymentInProgress) {
        if (showSettingsPinDialog || showSettingsDialog || showSettingsQuickPanel || paymentInProgress) {
            focusManager.clearFocus(force = true)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .pointerInput(focusManager) {
                detectTapGestures(onTap = { focusManager.clearFocus(force = true) })
            }
    ) {
        Image(
            painter = painterResource(id = R.drawable.my_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (!settings.carouselEnabled) {
            OrthodoxDonationPanel(settings, customAmountValue, onCustomAmountChange,
                paymentInProgress, onPayment)
        } else Column(
            modifier = Modifier.fillMaxSize()
                .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (compact) Arrangement.SpaceBetween else Arrangement.Top
        ) {
            AppHeader()
            DonationCarouselPanel(
                modifier = if (compact) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().weight(1f),
                settings = settings,
                customAmount = customAmountValue,
                onAmountChange = onCustomAmountChange,
                paymentInProgress = paymentInProgress,
                onPayment = onPayment
            )
            Box(Modifier.padding(bottom = if (compact) 8.dp else 14.dp)) {
                PsalmFooter()
            }
        }

        HiddenSettingsHotspot(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(96.dp),
            enabled = !paymentInProgress,
            onTripleTap = onHiddenSettingsTripleTap
        )
        HiddenSettingsHotspot(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(96.dp),
            enabled = !paymentInProgress,
            onTripleTap = onHiddenExitTripleTap
        )

        if (showSettingsQuickPanel) {
            SettingsQuickPanel(
                onOpenSettings = onOpenSettingsFromQuickPanel,
                onDismiss = onDismissSettingsQuickPanel
            )
        }
        if (showSettingsPinDialog) {
            SettingsPinDialog(
                onSuccess = onPinSuccess,
                onDismiss = onDismissPinDialog
            )
        }

        if (showSettingsDialog) {
            SettingsDialog(
                settings = settings,
                onSave = onSaveSettings,
                onDismiss = onDismissSettings
            )
        }

        paymentResult?.let {
            PaymentResultDialog(
                result = it,
                onDismiss = onClearResult
            )
        }
    }
}


@Composable
fun AppHeader() {
    val layout = currentPosLayout()
    // Preserve the requested physical offset using the shared layout profile.
    val extraTopPadding = with(LocalDensity.current) {
        layout.headerOffsetPx.toDp()
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = (if (layout.compact) 8.dp else 16.dp) + extraTopPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.orthodox_header),
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = CormorantFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = GoldDark
            )
        )
        Spacer(modifier = Modifier.height(if (layout.compact) 6.dp else 10.dp))

        if (layout.compact) {
            val ornamentSize = with(LocalDensity.current) {
                Modifier.size(COMPACT_CAROUSEL_WIDTH_PX.toDp(), 53.toDp())
            }
            AppOrnamentDivider(modifier = ornamentSize, contentScale = ContentScale.FillBounds)
        } else {
            AppOrnamentDivider()
        }
    }
}

private enum class DonationCardType { Custom, Temple, Orphanage }
private data class DonationCarouselItem(
    val title: String,
    val description: String,
    val amountText: String?,
    val actionLabel: String,
    val type: DonationCardType
)

@Composable
private fun PsalmFooter() {
    val fontSize = 16.sp
    val isTallPos = currentPosLayout().tall
    val rightPadding = with(LocalDensity.current) { 32.toDp() }
    if (isTallPos) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.psalm_quote),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = AlegreyaFontFamily,
                    fontStyle = FontStyle.Italic,
                    color = Color(0xFF8F6630),
                    fontSize = fontSize
                )
            )
            Text(
                text = stringResource(R.string.psalm_reference),
                modifier = Modifier.fillMaxWidth().padding(end = rightPadding),
                textAlign = TextAlign.End,
                style = TextStyle(
                    fontFamily = AlegreyaFontFamily,
                    fontStyle = FontStyle.Italic,
                    color = Color(0xFF8F6630),
                    fontSize = fontSize
                )
            )
        }
        return
    }
    Text(
        text = stringResource(R.string.psalm_footer),
        textAlign = TextAlign.Center,
        style = TextStyle(
            fontFamily = AlegreyaFontFamily,
            fontStyle = FontStyle.Italic,
            color = Color(0xFF8F6630),
            fontSize = fontSize
        )
    )
}

@Composable
fun AppOrnamentDivider(
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    Image(
        painter = painterResource(id = R.drawable.app_header_divider),
        contentDescription = null,
        contentScale = contentScale,
        modifier = modifier
            .width(416.dp)
            .height(if (currentPosLayout().compact) 36.dp else 53.dp)
    )
}

@Composable
fun CardOrnamentDivider(
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.card_divider),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .width(368.dp)
            .height(21.dp)
            .graphicsLayer {
                alpha = 0.92f
            }
    )
}


@Composable
internal fun HiddenSettingsHotspot(
    modifier: Modifier = Modifier,
    enabled: Boolean,
    onTripleTap: () -> Unit
) {
    Box(
        modifier = modifier.pointerInput(enabled) {
            var tapCount = 0
            var lastTapTs = 0L
            detectTapGestures(onTap = {
                if (!enabled) return@detectTapGestures
                val now = SystemClock.elapsedRealtime()
                tapCount = if (now - lastTapTs > SETTINGS_TRIPLE_TAP_TIMEOUT_MS) 1 else tapCount + 1
                lastTapTs = now
                if (tapCount >= 3) {
                    tapCount = 0
                    onTripleTap()
                }
            })
        }
    )
}

@Composable
internal fun SettingsQuickPanel(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.18f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onDismiss() },
        contentAlignment = Alignment.BottomStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = 16.dp, bottom = 16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.96f))
                .border(BorderStroke(1.dp, BorderGold), RoundedCornerShape(12.dp))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {}
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .border(
                        BorderStroke(1.dp, BorderGold.copy(alpha = 0.85f)),
                        CircleShape
                    )
                    .clickable { onOpenSettings() }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.settings_title_caps),
                    style = TextStyle(
                        fontFamily = AlegreyaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = GoldDark,
                        fontSize = 13.sp
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DonationCarouselPanel(
    modifier: Modifier = Modifier,
    settings: DonationSettings,
    customAmount: String,
    onAmountChange: (String) -> Unit,
    paymentInProgress: Boolean,
    onPayment: (BigDecimal) -> Unit
) {
    val layout = currentPosLayout()
    val feePercent = if (layout.compact) settings.donationFeePercent else 0
    val cardHeight = with(LocalDensity.current) {
        when {
            layout.compact -> 289.toDp()
            layout.tall -> 277.dp + 30.toDp()
            else -> 277.dp
        }
    }
    val compactCardWidth = with(LocalDensity.current) { COMPACT_CAROUSEL_WIDTH_PX.toDp() }
    val screenResumed = isScreenResumed()
    val customTitle = stringResource(R.string.custom_title_caps)
    val customDescription = stringResource(R.string.enter_any_amount)
    val contributionLabel = stringResource(R.string.contribute_caps)
    val templeTitle = stringResource(R.string.temple_title_caps)
    val templeDescription = stringResource(R.string.temple_needs)
    val donationLabel = stringResource(R.string.donate_caps)
    val orphanageTitle = stringResource(R.string.orphanage_title_caps)
    val orphanageDescription = stringResource(R.string.orphanage_description)
    val pages = buildList {
        if (settings.customAmountEnabled) {
            add(
                DonationCarouselItem(
                    title = customTitle,
                    description = customDescription,
                    amountText = null,
                    actionLabel = contributionLabel,
                    type = DonationCardType.Custom
                )
            )
        }
        if (settings.templeAmountEnabled) {
            add(
                DonationCarouselItem(
                    title = templeTitle,
                    description = templeDescription,
                    amountText = formatAmountGroups(settings.templeAmount) + " ₽",
                    actionLabel = donationLabel,
                    type = DonationCardType.Temple
                )
            )
        }
        if (settings.orphanageAmountEnabled) {
            add(
                DonationCarouselItem(
                    title = orphanageTitle,
                    description = orphanageDescription,
                    amountText = formatAmountGroups(settings.orphanageAmount) + " ₽",
                    actionLabel = donationLabel,
                    type = DonationCardType.Orphanage
                )
            )
        }
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    var amountEditing by remember { mutableStateOf(false) }

    LaunchedEffect(pages.size) {
        if (pages.isNotEmpty() && pagerState.currentPage >= pages.size) {
            pagerState.scrollToPage(pages.lastIndex)
        }
    }

    LaunchedEffect(pagerState, paymentInProgress, pages.size, screenResumed, amountEditing) {
        if (!screenResumed || paymentInProgress || pages.size < 2 || amountEditing) return@LaunchedEffect
        while (true) {
            delay(30_000)

            if (!paymentInProgress && pages.isNotEmpty()) {
                val nextPage = (pagerState.currentPage + 1) % pages.size
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val indicatorTopGap = 16.dp
        val dotSize = if (layout.compact) 16.dp else 14.dp
        val availableCardHeight = (maxHeight - 42.dp).coerceAtLeast(0.dp)
        val preferredCardHeight = if (layout.tall && !layout.compact) {
            (maxHeight * 0.62f).coerceIn(cardHeight, 380.dp)
        } else cardHeight
        val responsiveCardHeight = preferredCardHeight.coerceAtMost(availableCardHeight)
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (layout.compact) Modifier else Modifier.height(responsiveCardHeight))
            ) { page ->
                val item = pages[page]
                val donationAmount = parseDonationAmount(when (item.type) {
                    DonationCardType.Custom -> customAmount
                    DonationCardType.Temple -> settings.templeAmount
                    DonationCardType.Orphanage -> settings.orphanageAmount
                })
                val total = donationAmount?.let { donationTotalWithFee(it, feePercent) }

                val cardSize = if (layout.compact) {
                    Modifier.fillMaxWidth().wrapContentWidth().width(compactCardWidth)
                        .heightIn(min = cardHeight)
                } else {
                    Modifier.fillMaxWidth().padding(horizontal = layout.horizontalMargin.dp)
                        .height(responsiveCardHeight)
                }
                DonationCarouselCard(
                    modifier = cardSize,
                    item = item,
                    customAmount = customAmount,
                    paymentTotal = total,
                    feePercent = feePercent,
                    onAmountChange = onAmountChange,
                    paymentInProgress = paymentInProgress,
                    defaultAmount = settings.customDefaultAmount,
                    inputEnabled = page == pagerState.currentPage && !paymentInProgress,
                    onEditingChanged = { amountEditing = it },
                    onClick = { if (!paymentInProgress) total?.let(onPayment) }
                )
            }

            Spacer(modifier = Modifier.height(indicatorTopGap))

            CarouselPageIndicator(
                pageCount = pages.size,
                currentPage = pagerState.currentPage,
                dotSize = dotSize,
                dotGap = if (layout.compact) 16.dp else 10.dp
            )
        }
    }
}



@Composable
private fun DonationCarouselCard(
    modifier: Modifier = Modifier,
    item: DonationCarouselItem,
    customAmount: String,
    paymentTotal: BigDecimal?,
    feePercent: Int,
    onAmountChange: (String) -> Unit,
    paymentInProgress: Boolean,
    defaultAmount: String,
    inputEnabled: Boolean,
    onEditingChanged: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val layout = currentPosLayout()
    val cardShape = RoundedCornerShape(20.dp)
    val buttonShape = if (layout.compact) cardShape else CircleShape
    val amountColor = if (layout.compact) Color(0xFF9B7027) else TextMain
    val amountWeight = if (layout.compact) FontWeight.Bold else FontWeight.Normal

    Column(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                clip = false
            )
            .clip(cardShape)
            .background(Color.White)
            .border(
                border = BorderStroke(
                    width = 1.dp,
                    color = BorderGold.copy(alpha = 0.75f)
                ),
                shape = cardShape
            )
            .padding(start = 8.dp, top = if (layout.compact) 8.dp else 16.dp, end = 8.dp, bottom = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (layout.compact) Modifier else Modifier.weight(1f))
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = item.title,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = CormorantFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = GoldDark
                )
            )

            Text(
                text = item.description,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = AlegreyaFontFamily,
                    fontSize = 20.sp,
                    color = Color.Black.copy(alpha = 0.60f)
                )
            )

            if (!layout.compact) {
                Spacer(modifier = Modifier.height(5.dp))
                CardOrnamentDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(21.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (layout.compact) Modifier.padding(top = 24.dp) else Modifier.weight(1f)),
                contentAlignment = Alignment.Center
            ) {
                if (item.type == DonationCardType.Custom) {
                    AmountInput(
                        value = customAmount,
                        onValueChange = onAmountChange,
                        enabled = inputEnabled,
                        defaultAmount = defaultAmount,
                        onEditingChanged = onEditingChanged,
                        textColor = amountColor,
                        fontWeight = amountWeight
                    )
                } else {
                    Text(
                        text = item.amountText.orEmpty(),
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            fontFamily = TimesNewRomanFontFamily,
                            fontSize = CarouselAmountFontSize,
                            color = amountColor,
                            fontWeight = amountWeight
                        )
                    )
                }
            }
        }

        if (layout.compact) {
            DonationFeeNotice(paymentTotal, feePercent)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(layout.buttonHeight.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = buttonShape,
                    clip = false
                )
                .clip(buttonShape)
                .clickable(
                    enabled = !paymentInProgress && (!layout.compact || paymentTotal != null),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.button_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = if (paymentInProgress) 0.65f else 1f
                    }
            )

            Text(
                text = item.actionLabel,
                textAlign = TextAlign.Center,
                maxLines = 1,
                style = TextStyle(
                    fontFamily = CormorantFontFamily,
                    fontWeight = FontWeight.Bold,
                    brush = ButtonTextBrush,
                    fontSize = layout.buttonFont.sp,
                    lineHeight = layout.buttonFont.sp,
                    letterSpacing = 0.8.sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.50f),
                        offset = Offset(x = 0f, y = 1f),
                        blurRadius = 34f
                    )
                )
            )
        }
    }
}

@Composable
private fun DonationFeeNotice(paymentTotal: BigDecimal?, feePercent: Int) {
    val totalLabel = stringResource(R.string.donation_fee_total_label, feePercent)
    val total = paymentTotal?.let(::formatDonationAmount) ?: "—"
    val lines = listOf(
        buildAnnotatedString {
            append(totalLabel)
            append(' ')
            withStyle(SpanStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold)) {
                append(total)
            }
        },
        AnnotatedString(stringResource(R.string.donation_fee_consent_start)),
        AnnotatedString(stringResource(R.string.donation_fee_consent_end))
    )
    val style = TextStyle(
        fontFamily = AlegreyaFontFamily,
        fontSize = 14.sp,
        color = Color.Black.copy(alpha = 0.60f),
        textAlign = TextAlign.Center
    )
    val textMeasurer = rememberTextMeasurer()
    // Keep the measured notice height at 0% so the payment button stays in place.
    val visibility = if (feePercent > 0) Modifier else Modifier
        .drawWithContent {}
        .clearAndSetSemantics {}
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 8.dp).then(visibility)) {
        val availableWidth = (constraints.maxWidth - 1).coerceAtLeast(1)
        val fittedText = buildAnnotatedString {
            lines.forEachIndexed { index, line ->
                if (index > 0) append('\n')
                val width = textMeasurer.measure(line, style, softWrap = false).size.width
                if (width > availableWidth) {
                    withStyle(SpanStyle(textGeometricTransform = TextGeometricTransform(
                        scaleX = availableWidth.toFloat() / width
                    ))) { append(line) }
                } else {
                    append(line)
                }
            }
        }
        Text(fittedText, Modifier.fillMaxWidth(), softWrap = false, style = style)
    }
}

@Composable
private fun CarouselPageIndicator(
    pageCount: Int,
    currentPage: Int,
    dotSize: Dp,
    dotGap: Dp
) {
    Row(horizontalArrangement = Arrangement.spacedBy(dotGap), verticalAlignment = Alignment.CenterVertically) {
        repeat(pageCount) { index ->
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(if (index == currentPage) GoldDark else BorderGold.copy(alpha = 0.45f))
            )
        }
    }
}

@Composable
fun AmountInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier.width(368.dp).height(50.dp),
    fontSize: androidx.compose.ui.unit.TextUnit = CarouselAmountFontSize,
    enabled: Boolean = true,
    defaultAmount: String,
    onEditingChanged: (Boolean) -> Unit = {},
    textColor: Color = TextMain,
    borderColor: Color = BorderGold.copy(alpha = 0.75f),
    cornerRadius: androidx.compose.ui.unit.Dp = 12.dp,
    fontFamily: FontFamily = TimesNewRomanFontFamily,
    fontWeight: FontWeight = FontWeight.Normal
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val screenResumed = isScreenResumed()
    var inputFocused by remember { mutableStateOf(false) }
    var keyboardWasVisible by remember { mutableStateOf(false) }

    LaunchedEffect(inputFocused, keyboardVisible, enabled, screenResumed) {
        when {
            !inputFocused -> keyboardWasVisible = false
            !enabled || !screenResumed -> focusManager.clearFocus(force = true)
            keyboardVisible -> keyboardWasVisible = true
            keyboardWasVisible -> focusManager.clearFocus(force = true)
        }
    }
    val amountTextStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = textColor,
        textAlign = TextAlign.Center
    )

    val visibleText = formatAmountGroups(value).ifEmpty { "0" }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val textWidth = with(density) {
        textMeasurer.measure(AnnotatedString(visibleText), amountTextStyle).size.width.toDp()
    }
    val currencyWidth = with(density) {
        textMeasurer.measure(AnnotatedString("₽"), amountTextStyle).size.width.toDp()
    }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White)
            .border(
                BorderStroke(1.dp, borderColor),
                RoundedCornerShape(cornerRadius)
            )
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                focusRequester.requestFocus()
                keyboard?.show()
            }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        val inputWidth = (textWidth + 2.dp).coerceIn(28.dp,
            (maxWidth - currencyWidth - 4.dp).coerceAtLeast(28.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            BasicTextField(
                value = value,
                onValueChange = { input ->
                    onValueChange(normalizeAmountInput(input))
                },
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    keyboard?.hide()
                    focusManager.clearFocus(force = true)
                }),
                visualTransformation = AmountThousandsVisualTransformation(),
                textStyle = amountTextStyle.copy(textAlign = TextAlign.Center),
                modifier = Modifier.width(inputWidth).focusRequester(focusRequester)
                    .onFocusChanged { focus ->
                        if (focus.isFocused && !inputFocused) onValueChange("")
                        if (!focus.isFocused && inputFocused && parseDonationAmount(value) == null) {
                            onValueChange(defaultAmount)
                        }
                        if (inputFocused != focus.isFocused) onEditingChanged(focus.isFocused)
                        inputFocused = focus.isFocused
                    },
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = "0",
                                style = amountTextStyle.copy(
                                    color = MutedWarm.copy(alpha = 0.45f),
                                    textAlign = TextAlign.Center
                                )
                            )
                        }

                        innerTextField()
                    }
                }
            )

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = "₽",
                style = amountTextStyle
            )
        }
    }
}

internal fun formatAmountGroups(rawDigits: String): String {
    if (rawDigits.isEmpty()) return ""

    return buildString {
        rawDigits.forEachIndexed { index, char ->
            append(char)
            val remaining = rawDigits.length - index - 1
            if (remaining > 0 && remaining % 3 == 0) {
                append(' ')
            }
        }
    }
}

internal fun normalizeAmountInput(input: String): String {
    val digitsOnly = input.filter { it.isDigit() }
    val normalized = digitsOnly.trimStart('0').ifEmpty { if (digitsOnly.isEmpty()) "" else "0" }
    return normalized.take(8)
}

internal fun parseDonationAmount(input: String): BigDecimal? {
    val normalized = normalizeAmountInput(input)
    val parsed = normalized.toBigDecimalOrNull() ?: return null
    return parsed.takeIf { it > BigDecimal.ZERO }
}

internal class AmountThousandsVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val formatted = formatAmountGroups(raw)

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safeOffset = offset.coerceIn(0, raw.length)

                if (safeOffset == 0) return 0

                var digitsSeen = 0

                formatted.forEachIndexed { index, char ->
                    if (char.isDigit()) {
                        digitsSeen++

                        if (digitsSeen == safeOffset) {
                            return index + 1
                        }
                    }
                }

                return formatted.length
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safeOffset = offset.coerceIn(0, formatted.length)
                return formatted
                    .take(safeOffset)
                    .count { it.isDigit() }
                    .coerceIn(0, raw.length)
            }
        }

        return TransformedText(
            text = AnnotatedString(formatted),
            offsetMapping = offsetMapping
        )
    }
}

