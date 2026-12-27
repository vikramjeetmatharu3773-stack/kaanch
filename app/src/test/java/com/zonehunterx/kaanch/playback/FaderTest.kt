package com.zonehunterx.kaanch.playback

import kotlinx.coroutines.runBlocking
import org.junit.Test

class FaderTest {

    @Test
    fun `zero duration sets target immediately`() {
        var value = -1f
        runBlocking { Fader.ramp(0f, 1f, 0L) { value = it } }
        assert(value == 1f) { "immediate ramp must land on target" }
    }

    @Test
    fun `ramp ends at target`() {
        val seen = ArrayList<Float>()
        runBlocking { Fader.ramp(0f, 1f, 64L, stepMs = 16L) { seen.add(it) } }
        assert(seen.isNotEmpty()) { "ramp must emit values" }
        assert(seen.last() == 1f) { "final value must be the target" }
    }

    @Test
    fun `shouldFade true when either sound positive`() {
        assert(Fader.shouldFade(100, 0))
        assert(Fader.shouldFade(0, 100))
        assert(!Fader.shouldFade(0, 0))
    }
}
