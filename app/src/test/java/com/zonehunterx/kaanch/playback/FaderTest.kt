package com.zonehunterx.kaanch.playback

import kotlinx.coroutines.test.TestCoroutineDispatcher
import kotlinx.coroutines.test.runCurrentTest
import org.junit.Test

class FaderTest {

    @Test
    fun `zero duration sets target immediately`() = runCurrentTest {
        var value = 0f
        Fader.ramp(0f, 1f, 0L) { value = it }
        assert(value == 1f)
    }

    @Test
    fun `shouldFade true when either sound positive`() {
        assert(Fader.shouldFade(100, 0))
        assert(Fader.shouldFade(0, 100))
        assert(!Fader.shouldFade(0, 0))
    }
}
