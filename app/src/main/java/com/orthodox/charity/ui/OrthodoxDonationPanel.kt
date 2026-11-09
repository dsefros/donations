package com.orthodox.charity.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orthodox.charity.R
import com.orthodox.charity.settings.DonationSettings
import java.math.BigDecimal

@Composable
internal fun OrthodoxDonationPanel(
    settings: DonationSettings,
    customAmount: String,
    onAmountChange: (String) -> Unit,
    paymentInProgress: Boolean,
    onPayment: (BigDecimal) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val scale = (maxWidth.value / 480f).coerceAtMost(1.5f)
        val cardHeight = (175 * scale).dp
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.fillMaxWidth().height((61 * scale).dp), Alignment.Center) {
                Text(stringResource(R.string.orthodox_header),
                    fontFamily = CormorantFontFamily, fontWeight = FontWeight.Bold,
                    fontSize = (20 * scale).sp, color = Color(0xFF825B18),
                    textAlign = TextAlign.Center)
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = (16 * scale).dp),
                verticalArrangement = Arrangement.spacedBy((16 * scale).dp, Alignment.CenterVertically)
            ) {
                if (settings.customAmountEnabled) {
                    OrthodoxGridCard(
                        donationTarget = stringResource(R.string.custom_title_caps),
                        amount = customAmount, custom = true, scale = scale,
                        modifier = Modifier.fillMaxWidth().height((212 * scale).dp.coerceAtLeast(176.dp)),
                        paymentInProgress = paymentInProgress, onAmountChange = onAmountChange,
                        defaultAmount = settings.customDefaultAmount,
                        onClick = { parseDonationAmount(customAmount)?.let(onPayment) }
                    )
                }
                if (settings.templeAmountEnabled || settings.orphanageAmountEnabled) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((16 * scale).dp)) {
                        if (settings.templeAmountEnabled) OrthodoxGridCard(
                            donationTarget = stringResource(R.string.temple_title),
                            amount = settings.templeAmount, scale = scale,
                            modifier = Modifier.weight(1f).height(cardHeight.coerceAtLeast(112.dp)),
                            paymentInProgress = paymentInProgress,
                            onClick = { parseDonationAmount(settings.templeAmount)?.let(onPayment) }
                        )
                        if (settings.orphanageAmountEnabled) OrthodoxGridCard(
                            donationTarget = stringResource(R.string.orphanage_title),
                            amount = settings.orphanageAmount, scale = scale,
                            modifier = Modifier.weight(1f).height(cardHeight.coerceAtLeast(112.dp)),
                            paymentInProgress = paymentInProgress,
                            onClick = { parseDonationAmount(settings.orphanageAmount)?.let(onPayment) }
                        )
                    }
                }
            }
            Spacer(Modifier.height((16 * scale).dp))
        }
    }
}

@Composable
private fun OrthodoxGridCard(
    donationTarget: String,
    amount: String,
    scale: Float,
    modifier: Modifier,
    paymentInProgress: Boolean,
    custom: Boolean = false,
    onAmountChange: (String) -> Unit = {},
    defaultAmount: String = amount,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape((20 * scale).dp)
    Column(
        modifier.shadow(3.dp, shape).clip(shape).background(Color.White)
            .border(BorderStroke(1.dp, Color(0xFF92733A)), shape)
            .padding((16 * scale).dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (custom) {
            Box(Modifier.fillMaxWidth().height((31 * scale).dp), Alignment.TopCenter) {
                Text(stringResource(R.string.enter_own_amount),
                    fontFamily = CormorantFontFamily, fontWeight = FontWeight.Bold,
                    fontSize = (24 * scale).sp, color = Color(0xFF976617),
                    textAlign = TextAlign.Center)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            if (custom) AmountInput(amount, onAmountChange,
                modifier = Modifier.fillMaxWidth().height((77 * scale).dp.coerceAtLeast(48.dp))
                    .shadow(2.dp, shape),
                fontSize = (64 * scale).sp, enabled = !paymentInProgress,
                fontFamily = ArialFontFamily, fontWeight = FontWeight.Bold,
                defaultAmount = defaultAmount, textColor = Color.Black,
                borderColor = Color(0xFF92733A), cornerRadius = (20 * scale).dp)
            else Text(formatAmountGroups(amount) + " ₽", fontFamily = ArialFontFamily,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.offset(y = (-4 * scale).dp),
                fontSize = (48 * scale).sp, color = Color.Black, textAlign = TextAlign.Center)
        }
        if (custom) Spacer(Modifier.height((16 * scale).dp))
        Box(
            Modifier.fillMaxWidth().height((56 * scale).dp.coerceAtLeast(48.dp))
                .semantics { contentDescription = donationTarget }
                .clip(shape).clickable(enabled = !paymentInProgress,
                    role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Image(painterResource(R.drawable.button_bg), contentDescription = null,
                contentScale = ContentScale.Crop, alpha = if (paymentInProgress) .65f else 1f,
                modifier = Modifier.fillMaxSize())
            Text(stringResource(if (custom) R.string.contribute_caps else R.string.donate_caps),
                fontFamily = CormorantFontFamily, fontWeight = FontWeight.Bold,
                fontSize = (16 * scale).sp, color = Color.White, textAlign = TextAlign.Center)
        }
    }
}
