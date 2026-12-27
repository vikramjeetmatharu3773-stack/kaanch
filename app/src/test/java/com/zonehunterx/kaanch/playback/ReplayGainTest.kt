package com.zonehunterx.kaanch.playback

import org.junit.Test
import kotlin.math.abs

class ReplayGainTest {

    @Test
    fun `off mode returns unity gain`() {
        assert(ReplayGain.computeGain(ReplayGain.MODE_OFF, -6f, -6f, 0f) == 1f)
    }

    @Test
    fun `null track gain returns unity`() {
        assert(ReplayGain.computeGain(ReplayGain.MODE_TRACK, null, -6f, 0f) == 1f)
    }

    @Test
    fun `track gain applies positive db`() {
        // +6 dB with no preamp and no peak → ~2.0 linear
        val gain = ReplayGain.computeGain(ReplayGain.MODE_TRACK, 6f, 0f, 0f)
        assert(abs(gain - 2f) < 0.05f) { "expected ~2.0, got $gain" }
    }

    @Test
    fun `album mode uses album db`() {
        val album = ReplayGain.computeGain(ReplayGain.MODE_ALBUM, 0f, 6f, 0f)
        val track = ReplayGain.computeGain(ReplayGain.MODE_TRACK, 0f, 6f, 0f)
        assert(abs(album - 2f) < 0.05f) { "album mode must read albumDb" }
        assert(abs(track - 1f) < 0.01f) { "track mode must read trackDb" }
    }

    @Test
    fun `preamp shifts gain`() {
        val noPreamp = ReplayGain.computeGain(ReplayGain.MODE_TRACK, 0f, null, 0f)
        val withPreamp = ReplayGain.computeGain(ReplayGain.MODE_TRACK, 0f, null, 6f)
        assert(withPreamp > noPreamp) { "positive preamp must raise gain" }
    }

    @Test
    fun `gain never exceeds max`() {
        val gain = ReplayGain.computeGain(ReplayGain.MODE_TRACK, 40f, null, 24f)
        assert(gain <= ReplayGain.MAX_GAIN) { "gain must be capped at MAX_GAIN" }
    }

    @Test
    fun `peak ceiling clamps gain`() {
        // Huge gain with a loud peak must be pulled down to ceiling / peak.
        val gain = ReplayGain.computeGain(ReplayGain.MODE_TRACK, 40f, null, 0f, trackPeak = 0.9f)
        assert(gain * 0.9f <= ReplayGain.PEAK_CEILING + 0.001f) { "peak guard must hold" }
    }
}
