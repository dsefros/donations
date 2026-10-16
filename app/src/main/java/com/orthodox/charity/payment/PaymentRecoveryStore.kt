package com.orthodox.charity.payment

import android.content.Context
import android.content.SharedPreferences
import java.math.BigDecimal

internal data class PendingPayment(val amount: String, val startedAt: Long)

/** Written before launching payment; only a known result or an administrator clears it. */
internal class PaymentRecoveryStore(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(
        context.getSharedPreferences("payment_recovery", Context.MODE_PRIVATE)
    )

    fun pending(): PendingPayment? = if (prefs.getBoolean("pending", false)) {
        PendingPayment(prefs.getString("amount", "").orEmpty(), prefs.getLong("started_at", 0L))
    } else null

    fun begin(amount: BigDecimal): Boolean = prefs.edit()
        .putBoolean("pending", true)
        .putString("amount", amount.toPlainString())
        .putLong("started_at", System.currentTimeMillis())
        .commit()

    fun clear(): Boolean {
        val previous = pending() ?: return true
        if (prefs.edit().clear().commit()) return true
        // A failed commit still changes SharedPreferences in memory: restore the lock too.
        prefs.edit().putBoolean("pending", true).putString("amount", previous.amount)
            .putLong("started_at", previous.startedAt).commit()
        return false
    }
}
