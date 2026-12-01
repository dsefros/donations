package com.orthodox.charity.payment

import org.junit.Assert.assertEquals
import org.junit.Test

class DonationAmountsTest {
    @Test fun wholeRublesKeepTheSameDisplayFormat() {
        val total = donationTotalWithFee("2000".toBigDecimal(), 3)

        assertEquals("2060.00".toBigDecimal(), total)
        assertEquals("2 060 ₽", formatDonationAmount(total))
    }

    @Test fun fractionalFeeIsIncludedInThePaymentAndDisplayed() {
        val total = donationTotalWithFee("101".toBigDecimal(), 7)

        assertEquals("108.07".toBigDecimal(), total)
        assertEquals("108,07 ₽", formatDonationAmount(total))
    }

    @Test fun maximumDonationKeepsExactKopecks() {
        val total = donationTotalWithFee("99999999".toBigDecimal(), 3)

        assertEquals("102999998.97".toBigDecimal(), total)
        assertEquals("102 999 998,97 ₽", formatDonationAmount(total))
    }

    @Test fun zeroFeeKeepsTheOriginalDonationAmount() {
        val amount = "101".toBigDecimal()

        assertEquals(amount, donationTotalWithFee(amount, 0))
    }
}
