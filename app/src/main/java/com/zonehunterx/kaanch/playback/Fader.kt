package com.zonehunterx.kaanch.playback

import kotlinx.coroutines.delay

/** Ramps a volume from one value to another over a duration. Used for fades and crossfade. */
object Fader {
    suspend fun ramp(
        from: Float,
        to: Float,
        durationMs: Long,
        stepMs: Long = 16L,
        onValue: (Float) -> Unit
    ) {
        val duration = durationMs.coerceAtLeast(0L)
        if (duration == 0L) {
            onValue(to)
            return
        }
        val steps = (duration / stepMs).coerceAtLeast(1L)
        for (i in 1..steps) {
            onValue(from + (to - from) * (i.toFloat() / steps.toFloat()))
            delay(stepMs)
        }
        onValue(to)
    }

    fun shouldFade(playSoundMs: Long, pauseSoundMs: Long = 200L): Boolean = playSoundMs > 0L || pauseSoundMs > 0L
}
