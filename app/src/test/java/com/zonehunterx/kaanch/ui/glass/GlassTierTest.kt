package com.zonehunterx.kaanch.ui.glass

import org.junit.Test

class GlassTierTest {

    @Test
    fun `resolve returns SOLID for solid pref`() {
        assert(GlassTiers.resolve("solid", 30, false, false, false) == GlassTier.SOLID)
    }

    @Test
    fun `resolve returns LIQUID when supported`() {
        assert(GlassTiers.resolve("auto", 33, true, false, false) == GlassTier.LIQUID)
    }

    @Test
    fun `resolve falls back to FROSTED on SDK 31`() {
        assert(GlassTiers.resolve("auto", 31, false, false, false) == GlassTier.FROSTED)
    }

    @Test
    fun `resolve falls back to SOLID below SDK 31`() {
        assert(GlassTiers.resolve("auto", 30, false, false, false) == GlassTier.SOLID)
    }

    @Test
    fun `battery saver forces SOLID`() {
        assert(GlassTiers.resolve("auto", 33, true, true, true) == GlassTier.SOLID)
    }

    @Test
    fun `frosted on old SDK becomes SOLID`() {
        assert(GlassTiers.resolve("frosted", 30, false, false, false) == GlassTier.SOLID)
    }
}
