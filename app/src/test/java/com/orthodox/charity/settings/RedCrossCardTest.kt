package com.orthodox.charity.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class RedCrossCardTest {
    @Test fun movingCardChangesCarouselOrderWithoutChangingCards() {
        val cards = listOf(
            RedCrossCard("custom", "Custom", "10000"),
            RedCrossCard("children", "Children", "5000"),
            RedCrossCard("families", "Families", "15000")
        )

        assertEquals(listOf("families", "custom", "children"),
            moveRedCrossCard(cards, 2, 0).map { it.id })
        assertEquals("10000", moveRedCrossCard(cards, 2, 0)[1].amount)
        assertEquals(cards, moveRedCrossCard(cards, -1, 1))
    }
}
