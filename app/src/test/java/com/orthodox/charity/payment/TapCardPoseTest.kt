package com.orthodox.charity.payment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TapCardPoseTest {
    @Test fun depthMotionLoopsContinuouslyAndStaysWithinBounds() {
        assertEquals(tapDepthMotion(0f), tapDepthMotion(1f))
        assertEquals(tapDepthMotion(0f), tapDepthMotion(-1f))
        assertEquals(tapDepthMotion(1f), tapDepthMotion(2f))
        for (frame in 0..560) {
            val depth = tapDepthMotion(frame / 560f)
            assertTrue(depth.x in -1f..1f)
            assertTrue(depth.y in -1f..1f)
            assertTrue(depth.glow in 0f..1f)
        }
        assertTrue(tapDepthMotion(.25f).x > .99f)
        assertTrue(tapDepthMotion(.75f).x < -.99f)
        assertTrue(tapDepthMotion(.25f).glow > .99f)
    }

    @Test fun cycleStartsAndEndsOffscreenWithoutAVisibleJump() {
        assertEquals(tapCardPose(0f), tapCardPose(1f))
        // Include the rotated image's full bounds, not just its unrotated width.
        val pose = tapCardPose(1f)
        val angle = Math.toRadians(pose.rotation.toDouble())
        val rightEdge = -202f + pose.x + 632f / 2 +
            (632f * kotlin.math.cos(angle) + 484f * kotlin.math.sin(angle)) / 2
        assertTrue(rightEdge < 0)
    }

    @Test fun cardReachesAndHoldsTheDesignPosition() {
        for (time in listOf(.42f, .55f, .75f)) {
            val pose = tapCardPose(time)
            assertEquals(0f, pose.x, .01f)
            assertEquals(0f, pose.y, .01f)
            assertEquals(1f, pose.proximity, .001f)
        }
    }

    @Test fun animationStaysWithinItsVisualBounds() {
        for (frame in 0..560) {
            val pose = tapCardPose(frame / 560f)
            assertTrue(pose.proximity in 0f..1f)
            assertTrue(pose.x in -520f..0f)
            assertTrue(pose.y in 0f..34f)
        }
    }
}
