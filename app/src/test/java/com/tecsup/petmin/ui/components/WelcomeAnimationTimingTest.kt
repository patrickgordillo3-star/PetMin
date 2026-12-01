package com.tecsup.petmin.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class WelcomeAnimationTimingTest {
    @Test
    fun selectsTwentyFourFramesPerSecondWithoutRoundingDrift() {
        assertEquals(0, WelcomeAnimationTiming.frameAt(41_000_000L))
        assertEquals(1, WelcomeAnimationTiming.frameAt(42_000_000L))
        assertEquals(24, WelcomeAnimationTiming.frameAt(1_000_000_000L))
        assertEquals(48, WelcomeAnimationTiming.frameAt(2_000_000_000L))
    }

    @Test
    fun delayedRenderSelectsCurrentPoseRatherThanExtendingPlayback() {
        assertEquals(36, WelcomeAnimationTiming.frameAt(1_500_000_000L))
        assertEquals(168, WelcomeAnimationTiming.frameAt(7_000_000_000L))
        assertEquals(191, WelcomeAnimationTiming.frameAt(7_999_999_999L))
    }

    @Test
    fun restoredOrCompletedTimeNeverReadsOutsideFrameArray() {
        assertEquals(0, WelcomeAnimationTiming.frameAt(-1))
        assertEquals(8_000_000_000L, WelcomeAnimationTiming.DURATION_NANOS)
        assertEquals(191, WelcomeAnimationTiming.frameAt(WelcomeAnimationTiming.DURATION_NANOS))
        assertEquals(191, WelcomeAnimationTiming.frameAt(Long.MAX_VALUE))
    }
}
