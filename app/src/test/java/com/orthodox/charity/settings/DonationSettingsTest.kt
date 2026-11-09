package com.orthodox.charity.settings

import org.junit.Assert.*
import org.junit.Test

class DonationSettingsTest {
    @Test fun carouselIsOptIn() {
        assertFalse(DonationSettings().carouselEnabled)
    }

    @Test fun changingLayoutPreservesAmountsAndCardVisibility() {
        val settings = DonationSettings(customDefaultAmount = "2500", templeAmount = "1500",
            orphanageAmount = "3000", templeAmountEnabled = false)
        val carousel = settings.copy(carouselEnabled = true)
        assertTrue(carousel.carouselEnabled)
        assertEquals(settings, carousel.copy(carouselEnabled = false))
    }
}
