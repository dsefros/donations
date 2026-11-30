package com.orthodox.charity.ui

import org.junit.Assert.*
import org.junit.Test

class PosLayoutTest {
    @Test fun centermK6KeepsRequestedOffsets() {
        val layout = PosLayout(392f, 798f)
        assertTrue(layout.tall)
        assertFalse(layout.compact)
        assertEquals(50, layout.headerOffsetPx)
        assertEquals(108, layout.buttonHeight)
    }
    @Test fun square480PosGetsCompactControlsWithoutTallOffset() {
        val layout = PosLayout(320f, 320f)
        assertTrue(layout.compact)
        assertFalse(layout.tall)
        assertEquals(0, layout.headerOffsetPx)
        assertEquals(80, layout.buttonHeight)
    }
    @Test fun otherTallResolutionsDoNotDependOnPhysical720Pixels() {
        assertTrue(PosLayout(360f, 760f).tall)
        assertTrue(PosLayout(480f, 980f).tall)
    }
    @Test fun landscapeUsesAvailableHeight() {
        val layout = PosLayout(798f, 392f)
        assertTrue(layout.compact)
        assertFalse(layout.tall)
    }
    @Test fun narrowTallDisplayUsesCompactFontsAndKeepsOffset() {
        val layout = PosLayout(288f, 640f)
        assertTrue(layout.compact)
        assertTrue(layout.tall)
    }
}
