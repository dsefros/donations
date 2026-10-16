package com.orthodox.charity.ui

import androidx.compose.runtime.Composable
import com.orthodox.charity.BuildConfig
import com.orthodox.charity.payment.AppPaymentResult
import com.orthodox.charity.settings.DonationSettings
import java.math.BigDecimal

@Composable
fun DonationApp(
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
    if (BuildConfig.RED_CROSS_DESIGN) {
        RedCrossDonationApp(paymentResult, onClearResult, onPayment, customAmountValue,
            onCustomAmountChange, paymentInProgress, settings, showSettingsPinDialog,
            showSettingsDialog, showSettingsQuickPanel, onHiddenSettingsTripleTap,
            onHiddenExitTripleTap,
            onDismissSettingsQuickPanel, onOpenSettingsFromQuickPanel, onDismissPinDialog,
            onPinSuccess, onDismissSettings, onSaveSettings)
    } else {
        OrthodoxCharityApp(paymentResult, onClearResult, onPayment, customAmountValue,
            onCustomAmountChange, paymentInProgress, settings, showSettingsPinDialog,
            showSettingsDialog, showSettingsQuickPanel, onHiddenSettingsTripleTap,
            onHiddenExitTripleTap,
            onDismissSettingsQuickPanel, onOpenSettingsFromQuickPanel, onDismissPinDialog,
            onPinSuccess, onDismissSettings, onSaveSettings)
    }
}
