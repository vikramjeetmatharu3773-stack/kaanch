package com.zonehunterx.kaanch.data.media

import org.junit.Test

class ArtistSplitterTest {

    @Test
    fun `splits by default semicolon`() {
        assert(ArtistSplitter.split("A; B") == listOf("A", "B"))
    }

    @Test
    fun `splits by slash`() {
        assert(ArtistSplitter.split("A / B") == listOf("A", "B"))
    }

    @Test
    fun `splits by ampersand`() {
        assert(ArtistSplitter.split("A & B") == listOf("A", "B"))
    }

    @Test
    fun `single artist returns one`() {
        assert(ArtistSplitter.split("Solo Artist") == listOf("Solo Artist"))
    }

    @Test
    fun `empty returns empty`() {
        assert(ArtistSplitter.split("   ").isEmpty())
    }

    @Test
    fun `disabled returns whole string`() {
        assert(ArtistSplitter.split("A; B", enabled = false) == listOf("A; B"))
    }

    @Test
    fun `exceptions keep name together`() {
        val result = ArtistSplitter.split("Simon & Garfunkel", separators = listOf("&"), exceptions = listOf("Simon & Garfunkel"))
        assert(result == listOf("Simon & Garfunkel")) { "exception must not split, got $result" }
    }

    @Test
    fun `custom separators`() {
        assert(ArtistSplitter.split("A|B", separators = listOf("|")) == listOf("A", "B"))
    }
}
