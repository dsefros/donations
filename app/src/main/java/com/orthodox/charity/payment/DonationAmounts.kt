package com.orthodox.charity.payment

import java.math.BigDecimal
import java.math.RoundingMode

internal const val DONATION_TRANSFER_FEE_PERCENT = 3

internal fun donationTotalWithFee(amount: BigDecimal): BigDecimal =
    (amount + amount * DONATION_TRANSFER_FEE_PERCENT.toBigDecimal().movePointLeft(2))
        .setScale(2, RoundingMode.HALF_UP)

internal fun formatDonationAmount(amount: BigDecimal): String {
    val (rubles, kopecks) = amount.setScale(2, RoundingMode.HALF_UP).toPlainString().split('.')
    val grouped = rubles.reversed().chunked(3).joinToString(" ").reversed()
    return if (kopecks == "00") "$grouped ₽" else "$grouped,$kopecks ₽"
}
