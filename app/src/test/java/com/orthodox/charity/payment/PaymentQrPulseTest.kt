package com.orthodox.charity.payment

import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentQrPulseTest {
    @Test fun pulseKeepsTheOriginalModuleSizeRange() {
        assertEquals(1f, paymentQrPulseScale(0f, 0f), .00001f)
        assertEquals(.78f, paymentQrPulseScale(PI.toFloat(), 0f), .00001f)
        for (frame in 0 until 28) {
            for (offset in 0 until 31) {
                val scale = paymentQrPulseScale(frame * 2f * PI.toFloat() / 28,
                    offset * 2f * PI.toFloat() / 31)
                assertTrue(scale in .78f..1f)
            }
        }
    }

    @Test fun pulseReturnsToTheSameShapeAtTheLoopBoundary() {
        for (offset in 0 until 31) {
            val phase = offset * 2f * PI.toFloat() / 31
            assertEquals(paymentQrPulseScale(0f, phase),
                paymentQrPulseScale(2f * PI.toFloat(), phase), .00001f)
        }
    }
}
