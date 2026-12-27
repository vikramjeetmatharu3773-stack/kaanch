package com.zonehunterx.kaanch.playback

import org.junit.Test

class ReplayGainTest {

    @Test
    fun `dbToLinear converts`() {
        // 0 dB = 1.0
        assert(Math.abs(ReplayGain.dbToLinear(0f) - 1f) < 0.001)
        // +6 dB ≈ 2.0
        assert(Math.abs(ReplayGain.dbToLinear(6f) - 2f) < 0.1)
        // -inf dB = 0
        assert(ReplayGain.dbToLinear(Float.NEGATIVE_INFINITY) == 0f)
    }

    @Test
    fun `linearToDb converts`() {
        assert(Math.abs(ReplayGain.linearToDb(1f) - 0f) < 0.001)
        assert(Math.abs(ReplayGain.linearToDb(2f) - 6f) < 0.1)
    }

    @Test
    fun `clamp gain`() {
        assert(ReplayGain.clamp(-100f) == -60f)
        assert(ReplayGain.clamp(100f) == 60f)
        assert(Math.abs(ReplayGain.clamp(3f) - 3f) < 0.001)
    }
}
