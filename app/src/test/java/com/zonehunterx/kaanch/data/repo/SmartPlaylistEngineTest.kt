package com.zonehunterx.kaanch.data.repo

import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.db.SongUserEntity
import org.junit.Test

private fun testSong(key: String, title: String = "Title", artist: String = "Artist", genre: String = ""): SongEntity =
    SongEntity(
        key = key, mediaId = 0, uri = "/sdcard/$key.mp3", title = title, artist = artist,
        albumArtist = "", album = "", albumId = 0, genre = genre, composer = "", year = 0,
        track = 0, disc = 0, durationMs = 0, sizeBytes = 0, mime = "audio/mpeg", bitrate = 128,
        sampleRate = 44100, folder = "/sdcard", fileName = "$key.mp3", dateAdded = 0,
        dateModified = 0, replayTrackDb = null, replayAlbumDb = null
    )

class SmartPlaylistEngineTest {

    @Test
    fun `empty rules match everything`() {
        val songs = listOf(testSong("k1"))
        assert(SmartPlaylistEngine.evaluate(songs, SmartRules()).size == 1)
    }

    @Test
    fun `matchAll requires every condition`() {
        val songs = listOf(testSong("k1", "Rock Song", "Artist", "Rock"))
        val rules = SmartRules(
            matchAll = true,
            conditions = listOf(
                SmartCondition(field = "genre", op = "contains", value = "Rock"),
                SmartCondition(field = "artist", op = "eq", value = "Artist")
            )
        )
        assert(SmartPlaylistEngine.evaluate(songs, rules).size == 1)

        val fail = SmartRules(
            matchAll = true,
            conditions = listOf(SmartCondition(field = "genre", op = "contains", value = "Jazz"))
        )
        assert(SmartPlaylistEngine.evaluate(songs, fail).isEmpty())
    }

    @Test
    fun `matchAny requires one condition`() {
        val songs = listOf(testSong("k1", "Song", "Artist", "Rock"))
        val rules = SmartRules(
            matchAll = false,
            conditions = listOf(
                SmartCondition(field = "genre", op = "contains", value = "Jazz"),
                SmartCondition(field = "genre", op = "contains", value = "Rock")
            )
        )
        assert(SmartPlaylistEngine.evaluate(songs, rules).size == 1)
    }

    @Test
    fun `favorite condition uses user row`() {
        val songs = listOf(testSong("k1"))
        val users = mapOf("k1" to SongUserEntity(songKey = "k1", favorite = true))
        val rules = SmartRules(conditions = listOf(SmartCondition(field = "favorite", op = "eq", value = "1")))
        assert(SmartPlaylistEngine.evaluate(songs, rules, users).size == 1)

        val empty = SmartRules(conditions = listOf(SmartCondition(field = "favorite", op = "eq", value = "0")))
        assert(SmartPlaylistEngine.evaluate(songs, empty).size == 1)
    }

    @Test
    fun `limit truncates results`() {
        val songs = (1..5).map { testSong("k$it", "Song $it") }
        val rules = SmartRules(limit = 2)
        assert(SmartPlaylistEngine.evaluate(songs, rules).size == 2)
    }

    @Test
    fun `encode decode round trip`() {
        val rules = SmartRules(matchAll = false, conditions = listOf(SmartCondition(field = "genre", op = "eq", value = "Rock")))
        val text = SmartPlaylistEngine.encode(rules)
        assert(SmartPlaylistEngine.decode(text) == rules)
    }
}
