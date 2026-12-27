package com.zonehunterx.kaanch.data.repo

import com.zonehunterx.kaanch.data.db.SongEntity
import org.junit.Test

private fun testSong(key: String, title: String = "Title", artist: String = "Artist", genre: String = "", favorite: Boolean = false): SongEntity =
    SongEntity(
        key = key, mediaId = 0, uri = "/sdcard/$key.mp3", title = title, artist = artist,
        albumArtist = "", album = "", albumId = 0, genre = genre, composer = "", year = 0,
        track = 0, disc = 0, durationMs = 0, sizeBytes = 0, mime = "audio/mpeg", bitrate = 128,
        sampleRate = 44100, folder = "/sdcard", fileName = "$key.mp3", dateAdded = 0,
        dateModified = 0, replayTrackDb = null, replayAlbumDb = null
    ).copy(favorite = favorite)

class SmartPlaylistEngineTest {

    @Test
    fun `empty rules match everything`() {
        val engine = SmartPlaylistEngine()
        val song = testSong("k1")
        assert(engine.evaluate(listOf(song), SmartPlaylistEngine.SmartRules()).size == 1)
    }

    @Test
    fun `matchAll requires every condition`() {
        val engine = SmartPlaylistEngine()
        val song = testSong("k1", "Rock Song", "Artist", "Rock", favorite = true)

        val rules = SmartPlaylistEngine.SmartRules(matchAll = true, conditions = listOf(
            SmartCondition(field = "genre", op = "contains", value = "Rock"),
            SmartCondition(field = "favorite", op = "eq", value = "true")
        ))
        assert(engine.evaluate(listOf(song), rules).size == 1)

        val fail = SmartPlaylistEngine.SmartRules(matchAll = true, conditions = listOf(
            SmartCondition(field = "genre", op = "contains", value = "Jazz")
        ))
        assert(engine.evaluate(listOf(song), fail).isEmpty())
    }

    @Test
    fun `matchAny requires one condition`() {
        val engine = SmartPlaylistEngine()
        val song = testSong("k1", "Song", "Artist", "Rock")

        val rules = SmartPlaylistEngine.SmartRules(matchAll = false, conditions = listOf(
            SmartCondition(field = "genre", op = "contains", value = "Jazz"),
            SmartCondition(field = "genre", op = "contains", value = "Rock")
        ))
        assert(engine.evaluate(listOf(song), rules).size == 1)
    }

    @Test
    fun `limit truncates results`() {
        val engine = SmartPlaylistEngine()
        val songs = (1..5).map { testSong("k$it", "Song $it") }
        val rules = SmartPlaylistEngine.SmartRules(limit = 2)
        assert(engine.evaluate(songs, rules).size == 2)
    }
}
