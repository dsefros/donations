package com.orthodox.charity.ui

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orthodox.charity.payment.AppPaymentResult
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.offset

import com.orthodox.charity.R

@Composable
fun PaymentResultDialog(
    result: AppPaymentResult,
    onDismiss: () -> Unit
) {
    val layout = currentPosLayout()
    val resultOffset = with(LocalDensity.current) {
        layout.headerOffsetPx.toDp()
    }
    LaunchedEffect(result) {
        if (result == AppPaymentResult.Unknown) return@LaunchedEffect
        delay(10_000)
        onDismiss()
    }

    val dialogUi = when (result) {
        AppPaymentResult.Success -> DialogUi(
            icon = "☩",
            title = stringResource(R.string.donation_accepted_caps),
            message = stringResource(R.string.contribution_thanks),
            buttonLabel = stringResource(R.string.close_caps)
        )

        AppPaymentResult.Declined -> DialogUi(
            icon = "✕",
            title = stringResource(R.string.donation_declined_caps),
            message = stringResource(R.string.try_again),
            buttonLabel = stringResource(R.string.close_caps)
        )

        AppPaymentResult.Unknown -> DialogUi(
            icon = "!", title = stringResource(R.string.check_payment_caps),
            message = stringResource(R.string.unknown_status_detail),
            buttonLabel = stringResource(R.string.close_caps)
        )

        AppPaymentResult.Error -> DialogUi(
            icon = "!",
            title = stringResource(R.string.error_caps),
            message = stringResource(R.string.try_again),
            buttonLabel = stringResource(R.string.close_caps)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.26f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                onDismiss()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .height(if (result == AppPaymentResult.Unknown) 320.dp else 275.dp)
                .offset(y = resultOffset)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(BorderStroke(1.dp, BorderGold), RoundedCornerShape(12.dp))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {},
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            AppOrnamentDivider(
                modifier = Modifier
                    .width(296.dp)
                    .height(38.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = dialogUi.title,
                style = TextStyle(
                    fontFamily = CormorantFontFamily,
                    fontSize = 20.sp,
                    color = GoldDark,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            DialogStatusIcon(result = result)

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = dialogUi.message,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
                style = TextStyle(
                    fontFamily = AlegreyaFontFamily,
                    fontSize = 16.sp,
                    color = TextMain
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(CircleShape)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.dialog_close_button_bg),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )

                Text(
                    text = dialogUi.buttonLabel,
                    style = TextStyle(
                        brush = ButtonTextBrush,
                        fontFamily = CormorantFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold

                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DialogStatusIcon(
    result: AppPaymentResult
) {
    val iconRes = when (result) {
        AppPaymentResult.Success -> R.drawable.dialog_checked
        AppPaymentResult.Declined -> R.drawable.dialog_cancel
        AppPaymentResult.Error, AppPaymentResult.Unknown -> R.drawable.dialog_cancel
    }

    Image(
        painter = painterResource(id = iconRes),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(64.dp)
    )
}

private data class DialogUi(
    val icon: String,
    val title: String,
    val message: String,
    val buttonLabel: String
)


