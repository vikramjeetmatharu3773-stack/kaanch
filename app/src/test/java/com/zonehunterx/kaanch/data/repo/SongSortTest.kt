package com.zonehunterx.kaanch.data.repo

import com.zonehunterx.kaanch.data.db.SongEntity
import org.junit.Test

private fun testSong(key: String, title: String = "Title"): SongEntity =
    SongEntity(
        key = key, mediaId = 0, uri = "/sdcard/$key.mp3", title = title, artist = "Artist",
        albumArtist = "", album = "", albumId = 0, genre = "", composer = "", year = 0,
        track = 0, disc = 0, durationMs = 0, sizeBytes = 0, mime = "audio/mpeg", bitrate = 128,
        sampleRate = 44100, folder = "/sdcard", fileName = "$key.mp3", dateAdded = 0,
        dateModified = 0, replayTrackDb = null, replayAlbumDb = null
    )

class SongSortTest {

    @Test
    fun `sortTitle ascending`() {
        val songs = listOf(testSong("b", "B Song"), testSong("a", "A Song"))
        val sorted = SongSort.sort(songs, SongSort.TITLE, false)
        assert(sorted.map { it.title } == listOf("A Song", "B Song"))
    }

    @Test
    fun `sortTitle descending`() {
        val songs = listOf(testSong("a", "A Song"), testSong("b", "B Song"))
        val sorted = SongSort.sort(songs, SongSort.TITLE, true)
        assert(sorted.map { it.title } == listOf("B Song", "A Song"))
    }

    @Test
    fun `sortByPlays`() {
        val songs = listOf(
            testSong("a", "A"),
            testSong("b", "B")
        )
        val plays = mapOf("a" to 1, "b" to 5)
        val sorted = SongSort.sort(songs, SongSort.PLAYS, false, plays = plays)
        assert(sorted.map { it.title } == listOf("B", "A"))
    }
}
