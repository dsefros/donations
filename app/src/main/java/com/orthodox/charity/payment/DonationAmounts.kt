package com.orthodox.charity.payment

import java.math.BigDecimal
import java.math.RoundingMode

internal fun donationTotalWithFee(amount: BigDecimal, feePercent: Int): BigDecimal {
    if (feePercent == 0) return amount
    return (amount + amount * feePercent.toBigDecimal().movePointLeft(2))
        .setScale(2, RoundingMode.HALF_UP)
}

internal fun formatDonationAmount(amount: BigDecimal): String {
    val (rubles, kopecks) = amount.setScale(2, RoundingMode.HALF_UP).toPlainString().split('.')
    val grouped = rubles.reversed().chunked(3).joinToString(" ").reversed()
    return if (kopecks == "00") "$grouped ₽" else "$grouped,$kopecks ₽"
}
