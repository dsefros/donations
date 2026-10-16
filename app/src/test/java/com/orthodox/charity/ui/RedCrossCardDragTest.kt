package com.orthodox.charity.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class RedCrossCardDragTest {
    @Test fun neighboringCardsMakeRoomInBothDirections() {
        assertEquals(listOf(3, 0, 1, 2, 4), (0..4).map { redCrossDragSlot(it, 0, 3) })
        assertEquals(listOf(0, 2, 3, 4, 1), (0..4).map { redCrossDragSlot(it, 4, 1) })
        assertEquals((0..4).toList(), (0..4).map { redCrossDragSlot(it, 2, 2) })
    }
}
