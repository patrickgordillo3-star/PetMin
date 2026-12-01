package com.tecsup.petmin.ui.components

/** Frame selection uses elapsed time, so slower displays skip frames instead of extending the intro. */
internal object WelcomeAnimationTiming {
    const val FPS = 24
    const val FRAME_COUNT = 192
    const val DURATION_NANOS = (FRAME_COUNT * 1_000_000_000L + FPS - 1) / FPS

    fun frameAt(elapsedNanos: Long): Int =
        (elapsedNanos.coerceIn(0, DURATION_NANOS) * FPS / 1_000_000_000L)
            .toInt().coerceAtMost(FRAME_COUNT - 1)
}
