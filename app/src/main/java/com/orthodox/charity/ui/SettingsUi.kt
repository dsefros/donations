package com.orthodox.charity.ui

import com.orthodox.charity.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.orthodox.charity.BuildConfig
import com.orthodox.charity.settings.DONATION_FEE_PERCENT_RANGE
import com.orthodox.charity.settings.DonationSettings
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.foundation.layout.offset


private const val SETTINGS_PIN = "1234"
internal const val SETTINGS_TRIPLE_TAP_TIMEOUT_MS = 1000L

@Composable
fun SettingsPinDialog(onSuccess: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val pin = remember { mutableStateOf("") }
    val error = remember { mutableStateOf<String?>(null) }
    if (BuildConfig.RED_CROSS_DESIGN) {
        RedCrossSettingsPinDialog(pin.value, error.value, {
            pin.value = it.filter(Char::isDigit).take(12)
            error.value = null
        }, {
            if (pin.value == SETTINGS_PIN) onSuccess()
            else { error.value = context.getString(R.string.password_invalid); pin.value = "" }
        }, onDismiss)
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .offset(y = (-90).dp)
                .width(300.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(BorderStroke(1.dp, BorderGold), RoundedCornerShape(12.dp))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {}
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.pin_prompt_caps), style = TextStyle(fontFamily = CormorantFontFamily, fontSize = 20.sp, color = GoldDark))
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .border(BorderStroke(1.dp, BorderGold.copy(alpha = 0.75f)), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                BasicTextField(value = pin.value, onValueChange = {
                    val v = it.filter(Char::isDigit).take(4)
                    pin.value = v
                    error.value = null
                    if (v.length == 4) {
                        if (v == SETTINGS_PIN) onSuccess() else { error.value = context.getString(R.string.password_invalid); pin.value = "" }
                    }
                },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    textStyle = TextStyle(fontFamily = AlegreyaFontFamily, fontSize = 24.sp, textAlign = TextAlign.Center, color = TextMain),
                    modifier = Modifier.fillMaxWidth())
            }
            if (error.value != null) Text(error.value!!, color = Color.Red, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .border(BorderStroke(1.dp, BorderGold), CircleShape)
                    .clickable { onDismiss() }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(stringResource(R.string.close_caps), style = TextStyle(fontFamily = AlegreyaFontFamily, color = GoldDark, fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

@Composable
private fun RedCrossSettingsPinDialog(
    pin: String,
    error: String?,
    onPinChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()
        .background(Color.Black.copy(alpha = .5f))
        .clickable(onClick = onDismiss)) {
        val unit = maxWidth / 720f
        val vertical = maxHeight / 1280f
        Box(Modifier.offset(x = unit * 32f, y = vertical * 485f)
            .width(unit * 656f).height(vertical * 311f)
            .clip(RoundedCornerShape(unit * 30f)).background(Color.White)
            .clickable { }) {
            Text(stringResource(R.string.password_prompt),
                Modifier.fillMaxWidth().offset(y = vertical * 32f),
                color = Color.Black, fontWeight = FontWeight.Normal,
                fontSize = (unit.value * 40f).sp, textAlign = TextAlign.Center)
            Box(Modifier.offset(x = unit * 32f, y = vertical * 105f)
                .width(unit * 592f).height(vertical * 100f)
                .clip(RoundedCornerShape(unit * 30f)).background(Color.White)
                .border(BorderStroke(1.dp, RedCrossRed), RoundedCornerShape(unit * 30f)),
                contentAlignment = Alignment.Center) {
                BasicTextField(pin, onPinChange,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = unit * 20f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    textStyle = TextStyle(color = Color.Black, fontFamily = LocalTextStyle.current.fontFamily,
                        fontSize = (unit.value * 40f).sp, textAlign = TextAlign.Center))
            }
            if (error != null) Text(error,
                Modifier.fillMaxWidth().offset(y = vertical * 214f),
                color = RedCrossRed, fontSize = (unit.value * 22f).sp,
                textAlign = TextAlign.Center)
            Text(stringResource(R.string.cancel),
                Modifier.offset(x = unit * 256f, y = vertical * 238f)
                    .clip(CircleShape).clickable(onClick = onDismiss)
                    .padding(horizontal = unit * 16f, vertical = vertical * 8f),
                color = Color.Black, fontWeight = FontWeight.Normal,
                fontSize = (unit.value * 40f).sp)
            Text(stringResource(R.string.ok),
                Modifier.offset(x = unit * 531f, y = vertical * 238f)
                    .clip(CircleShape).clickable(onClick = onSubmit)
                    .padding(horizontal = unit * 16f, vertical = vertical * 8f),
                color = Color.Black, fontWeight = FontWeight.Normal,
                fontSize = (unit.value * 40f).sp)
        }
    }
}

@Composable
fun SettingsDialog(settings: DonationSettings, onSave: (DonationSettings) -> Unit, onDismiss: () -> Unit) {
    if (BuildConfig.RED_CROSS_DESIGN) {
        RedCrossSettingsDialog(settings, onSave, onDismiss)
        return
    }
    val context = LocalContext.current
    val custom = remember { mutableStateOf(settings.customDefaultAmount) }
    val temple = remember { mutableStateOf(settings.templeAmount) }
    val orphan = remember { mutableStateOf(settings.orphanageAmount) }
    val customEnabled = remember { mutableStateOf(settings.customAmountEnabled) }
    val templeEnabled = remember { mutableStateOf(settings.templeAmountEnabled) }
    val orphanEnabled = remember { mutableStateOf(settings.orphanageAmountEnabled) }
    val carouselEnabled = remember { mutableStateOf(settings.carouselEnabled) }
    val feePercent = remember { mutableStateOf(settings.donationFeePercent.toString()) }
    val error = remember { mutableStateOf<String?>(null) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 416.dp)
                .fillMaxWidth()
                .padding(12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(BorderStroke(1.dp, BorderGold), RoundedCornerShape(20.dp))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {}
                .padding(14.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(stringResource(R.string.settings_title_caps), style = TextStyle(fontFamily = CormorantFontFamily, fontSize = 20.sp, color = GoldDark), modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().toggleable(
                    value = carouselEnabled.value,
                    role = Role.Switch,
                    onValueChange = { carouselEnabled.value = it }
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.enable_carousel),
                    modifier = Modifier.weight(1f),
                    style = TextStyle(fontFamily = AlegreyaFontFamily, color = TextMain, fontSize = 14.sp))
                Switch(checked = carouselEnabled.value, onCheckedChange = null,
                    colors = SwitchDefaults.colors(checkedTrackColor = GoldDark))
            }
            SettingsNumberField(stringResource(R.string.donation_fee_percent), feePercent.value) {
                if (it.all { digit -> digit in '0'..'9' }) feePercent.value = it
            }
            SettingsNumberField(stringResource(R.string.custom_default_amount), custom.value) { custom.value = normalizeAmountInput(it) }
            SettingsCardToggle(
                checked = customEnabled.value,
                label = stringResource(R.string.show_custom_card),
                onCheckedChange = { customEnabled.value = it }
            )
            SettingsNumberField(stringResource(R.string.temple_title), temple.value) { temple.value = normalizeAmountInput(it) }
            SettingsCardToggle(
                checked = templeEnabled.value,
                label = stringResource(R.string.show_temple_card),
                onCheckedChange = { templeEnabled.value = it }
            )
            SettingsNumberField(stringResource(R.string.orphanage_title), orphan.value) { orphan.value = normalizeAmountInput(it) }
            SettingsCardToggle(
                checked = orphanEnabled.value,
                label = stringResource(R.string.show_orphanage_card),
                onCheckedChange = { orphanEnabled.value = it }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Spacer(modifier = Modifier.height(8.dp))
            error.value?.let { Text(it, color = Color.Red, fontSize = 13.sp) }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(BorderStroke(1.dp, BorderGold), CircleShape)
                        .clickable {
                    val c = normalizeAmountInput(custom.value)
                    val t = normalizeAmountInput(temple.value)
                    val o = normalizeAmountInput(orphan.value)
                    val fee = feePercent.value.toIntOrNull()
                    val anyCardEnabled = customEnabled.value || templeEnabled.value || orphanEnabled.value
                    if (!anyCardEnabled) {
                        error.value = context.getString(R.string.enable_card_required)
                        return@clickable
                    }
                    if (parseDonationAmount(c) == null || parseDonationAmount(t) == null || parseDonationAmount(o) == null) {
                        error.value = context.getString(R.string.amounts_positive)
                    } else if (fee == null || fee !in DONATION_FEE_PERCENT_RANGE) {
                        error.value = context.getString(R.string.donation_fee_percent_invalid)
                    } else {
                        onSave(
                            settings.copy(
                                customDefaultAmount = c,
                                templeAmount = t,
                                orphanageAmount = o,
                                customAmountEnabled = customEnabled.value,
                                templeAmountEnabled = templeEnabled.value,
                                orphanageAmountEnabled = orphanEnabled.value,
                                carouselEnabled = carouselEnabled.value,
                                donationFeePercent = fee
                            )
                        )
                        onDismiss()
                    }
                }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(stringResource(R.string.save_caps), style = TextStyle(fontFamily = AlegreyaFontFamily, color = GoldDark, fontWeight = FontWeight.SemiBold))
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(BorderStroke(1.dp, BorderGold), CircleShape)
                        .clickable { onDismiss() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(stringResource(R.string.close_caps), style = TextStyle(fontFamily = AlegreyaFontFamily, color = GoldDark, fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}

@Composable
private fun SettingsCardToggle(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = GoldDark,
                uncheckedColor = BorderGold,
                checkmarkColor = Color.White
            )
        )
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AlegreyaFontFamily,
                color = TextMain,
                fontSize = 14.sp
            )
        )
    }
}

@Composable
private fun SettingsNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    Text(label, style = TextStyle(fontFamily = AlegreyaFontFamily, color = TextMain, fontSize = 14.sp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp)
            .clip(RoundedCornerShape(7.dp))
            .border(BorderStroke(1.dp, BorderGold.copy(alpha = 0.75f)), RoundedCornerShape(7.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            textStyle = TextStyle(fontFamily = AlegreyaFontFamily, color = TextMain, fontSize = 16.sp)
        )
    }
}
