package com.orthodox.charity.payment

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.ActivityNotFoundException
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.lifecycleScope
import com.orthodox.charity.ui.AppEnvironment
import com.orthodox.charity.ui.isScreenResumed
import com.orthodox.charity.BuildConfig
import java.math.BigDecimal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect

class CardPresentingActivity : ComponentActivity() {
    companion object {
        const val EXTRA_AMOUNT = "extra_amount"
        const val EXTRA_CANCELLED_BY_USER = "extra_cancelled_by_user"
        const val EXTRA_RETRY_REQUESTED = "extra_retry_requested"
        fun createIntent(context: Context, amount: BigDecimal): Intent =
            Intent(context, CardPresentingActivity::class.java).putExtra(EXTRA_AMOUNT, amount.toPlainString())
    }
    private val model by lazy { ViewModelProvider(this)[PaymentViewModel::class.java] }
    private val hasWindowFocus = mutableStateOf(false)
    private var approvalSound: PaymentApprovalSound? = null
    private var pinEntryActive = false
    private var pinUiLaunched = false
    private var pinReturnPending = false
    private var pinReturnConfirmed = false
    private var pinReturnJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pinReturnPending = savedInstanceState?.getBoolean("pin_return_pending") ?: false
        pinReturnConfirmed = savedInstanceState?.getBoolean("pin_return_confirmed") ?: false
        val amount = intent.getStringExtra(EXTRA_AMOUNT)?.toBigDecimalOrNull()
        if (amount == null || amount <= BigDecimal.ZERO) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }
        // Retain a live operation on recreation; never resubmit one after process death.
        if (savedInstanceState != null && model.controller.session.value.phase == PaymentPhase.Idle) {
            deliver(AppPaymentResult.Unknown)
            finish()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableImmersiveMode()
        try { approvalSound = PaymentApprovalSound(this) } catch (_: RuntimeException) {
            Log.w("CardPresentingActivity", "Payment approval sound unavailable")
        }
        // Track the secure PIN handoff independently of Compose frame work.
        lifecycleScope.launch {
            model.controller.session.collect {
                pinEntryActive = it.phase == PaymentPhase.PinEntering
                if (pinEntryActive) pinReturnConfirmed = false
                if (it.pinEntryRequested && !pinReturnConfirmed) pinReturnPending = true
                // Only a real processing/result event ends the secure PIN handoff.
                // A delayed-response watchdog alone must not cover a PIN screen.
                if (pinReturnPending && (it.pinEntryCompleted || it.isTerminal)) {
                    scheduleReturnFromPinUi()
                }
            }
        }
        setContent {
            AppEnvironment {
                BackHandler(enabled = true) { }
                val session = model.controller.session.collectAsState().value
                val amountText = formatDonationAmount(amount).let {
                    if (BuildConfig.RED_CROSS_DESIGN) it.replace("₽", "֏") else it
                }
                val onApprovalVisible = {
                    if (approvalSound != null && model.controller.claimApprovalSignal()) {
                        approvalSound?.playOnce()
                    }
                }
                if (BuildConfig.RED_CROSS_DESIGN) {
                    RedCrossPaymentScreen(amountText, session,
                        isScreenResumed() && hasWindowFocus.value,
                        onCancel = { model.controller.cancel() },
                        onEnterPin = { openPaymentPinUi() },
                        onApprovalVisible = onApprovalVisible,
                        onHome = { finish() },
                        onRetry = {
                            val outcome = session.result
                            if (outcome == AppPaymentResult.Declined || outcome == AppPaymentResult.Error) {
                                setResult(Activity.RESULT_OK, Intent()
                                    .putExtra(PaymentResultContract.EXTRA_RESULT, PaymentResultContract.encode(outcome))
                                    .putExtra(EXTRA_RETRY_REQUESTED, true)
                                    .putExtra(EXTRA_AMOUNT, intent.getStringExtra(EXTRA_AMOUNT)))
                                finish()
                            }
                        })
                } else {
                    CardPresentingScreen(amountText, session,
                        isScreenResumed() && hasWindowFocus.value,
                        onCancel = { model.controller.cancel() },
                        onEnterPin = { openPaymentPinUi() },
                        onApprovalVisible = onApprovalVisible)
                }
                LaunchedEffect(session.phase) {
                    val result = session.result
                    if (result != null) {
                        val presented = result != AppPaymentResult.Unknown
                        deliver(result, presented)
                        if (presented && !BuildConfig.RED_CROSS_DESIGN) {
                            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                                delay(5_000)
                                finish()
                            }
                        } else if (!presented) finish()
                    } else if (session.phase == PaymentPhase.PinEntering) {
                        // Give SmartSkyPos time to open its own screen. If we still cover it,
                        // bring its existing task forward without starting another transaction.
                        delay(350)
                        if (hasWindowFocus.value && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            openPaymentPinUi()
                        }
                    } else if (session.phase == PaymentPhase.Cancelled) {
                        setResult(Activity.RESULT_CANCELED, Intent().putExtra(EXTRA_CANCELLED_BY_USER, true))
                        finish()
                    }
                }
            }
        }
        model.controller.start(amount)
    }

    private fun deliver(result: AppPaymentResult, presented: Boolean = false) {
        setResult(Activity.RESULT_OK, Intent().putExtra(PaymentResultContract.EXTRA_RESULT,
            PaymentResultContract.encode(result)).putExtra(PaymentResultContract.EXTRA_RESULT_PRESENTED, presented))
    }
    override fun onResume() { super.onResume(); enableImmersiveMode() }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("pin_return_pending", pinReturnPending)
        outState.putBoolean("pin_return_confirmed", pinReturnConfirmed)
        super.onSaveInstanceState(outState)
    }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        hasWindowFocus.value = hasFocus
        if (hasFocus) enableImmersiveMode()
    }
    override fun onDestroy() {
        approvalSound?.close()
        approvalSound = null
        super.onDestroy()
    }
    private fun enableImmersiveMode() {
        if (pinEntryActive) return
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun openPaymentPinUi() {
        if (model.controller.session.value.phase != PaymentPhase.PinEntering) return
        if (pinUiLaunched) return
        val launch = packageManager.getLaunchIntentForPackage("com.skytech.smartskypos")
        if (launch == null) {
            Log.w("CardPresentingActivity", "SmartSkyPos launch Activity unavailable")
            return
        }
        // Use the public launcher entry point; the private PIN Activity requires vendor context.
        try {
            startActivity(launch)
            pinUiLaunched = true
        } catch (_: ActivityNotFoundException) {
            Log.w("CardPresentingActivity", "SmartSkyPos PIN UI handoff unavailable")
        } catch (_: SecurityException) {
            Log.w("CardPresentingActivity", "SmartSkyPos PIN UI handoff denied")
        }
    }

    private fun returnFromPinUi() {
        if (isFinishing || isDestroyed) return
        try {
            (getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager)
                .moveTaskToFront(taskId, 0)
        } catch (_: SecurityException) {
            Log.w("CardPresentingActivity", "Return task from SmartSkyPos PIN UI denied")
        }
        try {
            // Reuse this Activity and its live transaction; do not launch MainActivity
            // or create a new payment screen with another transaction.
            startActivity(Intent(this, CardPresentingActivity::class.java)
                .putExtra(EXTRA_AMOUNT, intent.getStringExtra(EXTRA_AMOUNT))
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        } catch (_: ActivityNotFoundException) {
            Log.w("CardPresentingActivity", "Payment Activity unavailable after PIN entry")
        } catch (_: SecurityException) {
            Log.w("CardPresentingActivity", "Return Activity from SmartSkyPos PIN UI denied")
        }
    }

    private fun scheduleReturnFromPinUi() {
        if (pinReturnJob?.isActive == true || isFinishing || isDestroyed) return
        pinReturnJob = lifecycleScope.launch {
            // SSP may open its main Activity while dismissing the PIN Activity.
            // Observe a short settling window rather than acknowledging a launch request.
            repeat(12) {
                val session = model.controller.session.value
                if (!session.pinEntryCompleted && !session.isTerminal) return@launch
                if (isFinishing || isDestroyed) return@launch
                if (!hasWindowFocus.value || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    returnFromPinUi()
                }
                delay(250)
            }
            val session = model.controller.session.value
            if ((session.pinEntryCompleted || session.isTerminal) && hasWindowFocus.value &&
                lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                pinReturnConfirmed = true
                pinReturnPending = false
                pinUiLaunched = false
            } else {
                Log.w("CardPresentingActivity", "Payment screen did not regain focus after PIN entry")
            }
        }
    }
}
