package com.zonehunterx.kaanch.playback

import com.zonehunterx.kaanch.data.db.BookmarkEntity
import org.junit.Test

class BookmarksTest {

    @Test
    fun `isValid rejects negative position`() {
        assert(!Bookmarks.isValid(-1, 100000))
    }

    @Test
    fun `isValid accepts position within duration`() {
        assert(Bookmarks.isValid(5000, 100000))
    }

    @Test
    fun `isValid accepts when duration unknown`() {
        assert(Bookmarks.isValid(5000, 0))
    }

    @Test
    fun `create trims label and uses default`() {
        val b = Bookmarks.create("song1", 5000, "   ")
        assert(b.songKey == "song1")
        assert(b.positionMs == 5000L)
        assert(b.label == "0:05")
    }

    @Test
    fun `create uses custom label`() {
        val b = Bookmarks.create("song1", 61000, "Chorus")
        assert(b.label == "Chorus")
    }

    @Test
    fun `sorted orders by position`() {
        val list = listOf(
            BookmarkEntity(songKey = "s", positionMs = 30000, label = "C"),
            BookmarkEntity(songKey = "s", positionMs = 10000, label = "A"),
            BookmarkEntity(songKey = "s", positionMs = 20000, label = "B")
        )
        val sorted = Bookmarks.sorted(list)
        assert(sorted.map { it.positionMs } == listOf(10000, 20000, 30000))
    }

    @Test
    fun `format minutes and seconds`() {
        assert(Bookmarks.format(5000) == "0:05")
        assert(Bookmarks.format(61000) == "1:01")
        assert(Bookmarks.format(3661000) == "1:01:01")
        assert(Bookmarks.format(-100) == "0:00")
    }
}
