package com.zonehunterx.kaanch.data.media

import org.junit.Test

class ArtistSplitterTest {

    @Test
    fun `splits by semicolon`() {
        assert(ArtistSplitter.split("A;B") == listOf("A", "B"))
    }

    @Test
    fun `splits by pipe`() {
        assert(ArtistSplitter.split("A|B") == listOf("A", "B"))
    }

    @Test
    fun `splits by ampersand`() {
        assert(ArtistSplitter.split("A&B") == listOf("A", "B"))
    }

    @Test
    fun `single artist returns one`() {
        assert(ArtistSplitter.split("Solo Artist") == listOf("Solo Artist"))
    }

    @Test
    fun `empty returns empty`() {
        assert(ArtistSplitter.split("").isEmpty())
    }
}
