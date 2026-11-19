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
        assertEquals(67, WelcomeAnimationTiming.frameAt(2_833_333_333L))
    }

    @Test
    fun restoredOrCompletedTimeNeverReadsOutsideFrameArray() {
        assertEquals(0, WelcomeAnimationTiming.frameAt(-1))
        assertEquals(67, WelcomeAnimationTiming.frameAt(WelcomeAnimationTiming.DURATION_NANOS))
        assertEquals(67, WelcomeAnimationTiming.frameAt(Long.MAX_VALUE))
    }
}
