package com.orthodox.charity

import android.app.Activity
import android.app.ActivityManager
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.orthodox.charity.payment.AppPaymentResult
import com.orthodox.charity.payment.PaymentResultContract
import com.orthodox.charity.payment.CardPresentingActivity
import com.orthodox.charity.settings.AppSettingsStorage
import com.orthodox.charity.settings.DonationSettings
import com.orthodox.charity.payment.PaymentGateway
import com.orthodox.charity.payment.SkyTechPaymentGateway
import com.orthodox.charity.payment.PaymentRecoveryStore
import com.orthodox.charity.payment.PendingPayment
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import com.orthodox.charity.ui.*

class MainActivity : ComponentActivity() {
    private val paymentGateway: PaymentGateway = SkyTechPaymentGateway()
    private val paymentResult = mutableStateOf<AppPaymentResult?>(null)
    private lateinit var settingsStorage: AppSettingsStorage
    private val donationSettings = mutableStateOf(DonationSettings())
    private val showSettingsPinDialog = mutableStateOf(false)
    private val showSettingsDialog = mutableStateOf(false)
    private val showSettingsQuickPanel = mutableStateOf(false)
    private val customAmount = mutableStateOf("2000")
    private val paymentInProgress = mutableStateOf(false)
    private lateinit var recoveryStore: PaymentRecoveryStore
    private val recoveryBlocked = mutableStateOf(false)
    private val pendingPayment = mutableStateOf<PendingPayment?>(null)
    private val showRecoveryPin = mutableStateOf(false)
    private val showRecoveryDialog = mutableStateOf(false)
    private val recoveryBusy = mutableStateOf(false)
    private val recoveryError = mutableStateOf<String?>(null)
    private var exitAfterPin = false

    private val posLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result: ActivityResult ->
        handlePaymentResult(result)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        settingsStorage = AppSettingsStorage(this, BuildConfig.DEFAULT_DONATION_AMOUNT,
            if (BuildConfig.RED_CROSS_DESIGN) "donation_settings_red_cross" else "donation_settings")
        donationSettings.value = settingsStorage.load()
        customAmount.value = donationSettings.value.customDefaultAmount
        recoveryStore = PaymentRecoveryStore(this)
        pendingPayment.value = recoveryStore.pending()
        if (pendingPayment.value != null) requirePaymentReview()

        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            WindowManager.LayoutParams.FLAG_FULLSCREEN or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        enableImmersiveMode()

        setContent {
            AppEnvironment {
                Box(Modifier.fillMaxSize()) {
                    DonationApp(
                        paymentResult = paymentResult.value,
                        onClearResult = {
                            if (recoveryBlocked.value) showRecoveryPin.value = true
                            else paymentResult.value = null
                        },
                        onPayment = ::launchPayment,
                        customAmountValue = customAmount.value,
                        onCustomAmountChange = { customAmount.value = it },
                        paymentInProgress = paymentInProgress.value || recoveryBlocked.value,
                        settings = donationSettings.value,
                        showSettingsPinDialog = showSettingsPinDialog.value,
                        showSettingsDialog = showSettingsDialog.value,
                        showSettingsQuickPanel = showSettingsQuickPanel.value,
                        onHiddenSettingsTripleTap = {
                            if (!paymentInProgress.value) showSettingsQuickPanel.value = true
                        },
                        onHiddenExitTripleTap = {
                            if (!paymentInProgress.value) {
                                exitAfterPin = true
                                showSettingsQuickPanel.value = false
                                showSettingsPinDialog.value = true
                            }
                        },
                        onDismissSettingsQuickPanel = { showSettingsQuickPanel.value = false },
                        onOpenSettingsFromQuickPanel = {
                            exitAfterPin = false
                            showSettingsQuickPanel.value = false
                            showSettingsPinDialog.value = true
                        },
                        onDismissPinDialog = {
                            showSettingsPinDialog.value = false
                            exitAfterPin = false
                        },
                        onPinSuccess = {
                            showSettingsPinDialog.value = false
                            if (exitAfterPin) {
                                exitAfterPin = false
                                exitApp()
                            } else showSettingsDialog.value = true
                        },
                        onDismissSettings = { showSettingsDialog.value = false },
                        onSaveSettings = { newSettings ->
                            donationSettings.value = newSettings
                            settingsStorage.save(newSettings)
                            customAmount.value = newSettings.customDefaultAmount
                        }
                    )
                    if (showRecoveryPin.value) SettingsPinDialog(
                        onSuccess = {
                            showRecoveryPin.value = false
                            recoveryError.value = null
                            showRecoveryDialog.value = true
                        },
                        onDismiss = { showRecoveryPin.value = false }
                    )
                    if (showRecoveryDialog.value) PaymentRecoveryDialog(
                        pending = pendingPayment.value,
                        busy = recoveryBusy.value,
                        error = recoveryError.value,
                        onCheck = ::openPaymentHistory,
                        onConfirm = ::confirmPaymentReview,
                        onDismiss = { if (!recoveryBusy.value) showRecoveryDialog.value = false }
                    )
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)

        if (hasFocus) {
            enableImmersiveMode()
        }
    }

    @Deprecated("Disabled")
    override fun onBackPressed() = Unit

    private fun exitApp() {
        if (getSystemService(ActivityManager::class.java).lockTaskModeState !=
            ActivityManager.LOCK_TASK_MODE_NONE
        ) {
            stopLockTask()
        }
        finishAffinity()
    }

    private fun enableImmersiveMode() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                )
    }

    private fun launchPayment(amount: BigDecimal) {
        if (paymentInProgress.value || recoveryBlocked.value || amount <= BigDecimal.ZERO) return
        paymentInProgress.value = true
        paymentResult.value = null
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) { recoveryStore.begin(amount) }
            if (!saved) {
                paymentInProgress.value = false
                Toast.makeText(this@MainActivity, R.string.payment_recovery_storage_error, Toast.LENGTH_LONG).show()
                return@launch
            }
            pendingPayment.value = recoveryStore.pending()
            try {
                posLauncher.launch(CardPresentingActivity.createIntent(this@MainActivity, amount))
            } catch (_: RuntimeException) {
                requirePaymentReview()
            }
        }
    }

    private fun requirePaymentReview() {
        paymentInProgress.value = false
        recoveryBlocked.value = true
        pendingPayment.value = recoveryStore.pending()
        paymentResult.value = AppPaymentResult.Unknown
    }

    private fun handlePaymentResult(result: ActivityResult) {
        val cancelledByUser = result.data?.getBooleanExtra(
            CardPresentingActivity.EXTRA_CANCELLED_BY_USER,
            false
        ) == true
        val mappedResult = if (cancelledByUser) null
            else if (result.resultCode == Activity.RESULT_OK && result.data != null)
                paymentGateway.mapTransactionResult(result.data) else AppPaymentResult.Unknown
        if (mappedResult == AppPaymentResult.Unknown) {
            requirePaymentReview()
            return
        }
        val retryAmount = if (BuildConfig.RED_CROSS_DESIGN &&
            (mappedResult == AppPaymentResult.Declined || mappedResult == AppPaymentResult.Error) &&
            result.data?.getBooleanExtra(CardPresentingActivity.EXTRA_RETRY_REQUESTED, false) == true) {
            result.data?.getStringExtra(CardPresentingActivity.EXTRA_AMOUNT)?.toBigDecimalOrNull()
                ?.takeIf { it > BigDecimal.ZERO }
        } else null
        val alreadyPresented = result.data?.getBooleanExtra(
            PaymentResultContract.EXTRA_RESULT_PRESENTED, false) == true
        lifecycleScope.launch {
            if (!withContext(Dispatchers.IO) { recoveryStore.clear() }) {
                requirePaymentReview()
                return@launch
            }
            pendingPayment.value = null
            recoveryBlocked.value = false
            paymentInProgress.value = false
            paymentResult.value = if (mappedResult == AppPaymentResult.Success || alreadyPresented) null else mappedResult
            customAmount.value = donationSettings.value.customDefaultAmount
            if (retryAmount != null) launchPayment(retryAmount)
        }
    }

    private fun openPaymentHistory() {
        val intent = packageManager.getLaunchIntentForPackage("com.skytech.smartskypos")
        try {
            if (intent == null) {
                recoveryError.value = getString(R.string.payment_recovery_app_unavailable)
            } else startActivity(intent)
        } catch (_: RuntimeException) {
            recoveryError.value = getString(R.string.payment_recovery_app_unavailable)
        }
    }

    private fun confirmPaymentReview() {
        if (recoveryBusy.value || !showRecoveryDialog.value) return
        recoveryBusy.value = true
        lifecycleScope.launch {
            val cleared = withContext(Dispatchers.IO) { recoveryStore.clear() }
            recoveryBusy.value = false
            if (cleared) {
                pendingPayment.value = null
                recoveryBlocked.value = false
                paymentResult.value = null
                customAmount.value = donationSettings.value.customDefaultAmount
                showRecoveryDialog.value = false
            } else recoveryError.value = getString(R.string.payment_recovery_storage_error)
        }
    }
}
