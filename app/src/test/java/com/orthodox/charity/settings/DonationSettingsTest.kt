package com.orthodox.charity.settings

import org.junit.Assert.*
import org.junit.Test

class DonationSettingsTest {
    @Test fun carouselIsEnabledByDefault() {
        assertTrue(DonationSettings().carouselEnabled)
    }

    @Test fun defaultFeeKeepsTheExistingRate() {
        assertEquals(3, DonationSettings().donationFeePercent)
    }

    @Test fun changingLayoutPreservesDonationSettings() {
        val settings = DonationSettings(customDefaultAmount = "2500", templeAmount = "1500",
            orphanageAmount = "3000", templeAmountEnabled = false, donationFeePercent = 0)
        val grid = settings.copy(carouselEnabled = false)
        assertFalse(grid.carouselEnabled)
        assertEquals(settings, grid.copy(carouselEnabled = true))
    }
}
