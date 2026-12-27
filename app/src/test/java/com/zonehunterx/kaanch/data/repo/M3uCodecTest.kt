package com.zonehunterx.kaanch.data.repo

import com.zonehunterx.kaanch.data.db.SongEntity
import org.junit.Test

fun testSong(key: String, title: String = "Title", artist: String = "Artist"): SongEntity =
    SongEntity(
        key = key, mediaId = 0, uri = "/sdcard/$key.mp3", title = title, artist = artist,
        albumArtist = "", album = "", albumId = 0, genre = "", composer = "", year = 0,
        track = 0, disc = 0, durationMs = 0, sizeBytes = 0, mime = "audio/mpeg", bitrate = 128,
        sampleRate = 44100, folder = "/sdcard", fileName = "$key.mp3", dateAdded = 0,
        dateModified = 0, replayTrackDb = null, replayAlbumDb = null
    )

class M3uCodecTest {

    @Test
    fun `write produces valid M3U`() {
        val songs = listOf(
            testSong("k1", "Song One", "Artist A").copy(uri = "/sdcard/a.mp3", durationMs = 123000),
            testSong("k2", "Song Two").copy(artist = "", uri = "/sdcard/b.mp3", durationMs = 456000)
        )
        val text = M3uCodec.write(songs)
        assert(text.startsWith("#EXTM3U\n"))
        assert(text.contains("#EXTINF:123,Artist A - Song One"))
        assert(text.contains("/sdcard/a.mp3"))
        assert(text.contains("#EXTINF:456,Unknown - Song Two"))
    }

    @Test
    fun `parse reads EXTINF entries`() {
        val text = "#EXTM3U\n#EXTINF:123,Artist - Title\n/path/to/song.mp3\n"
        val doc = M3uCodec.parse(text)
        assert(doc.entries.size == 1)
        assert(doc.entries[0].durationSec == 123)
        assert(doc.entries[0].title == "Artist - Title")
        assert(doc.entries[0].path == "/path/to/song.mp3")
    }

    @Test
    fun `parse handles BOM and CRLF`() {
        val text = "\uFEFF#EXTM3U\r\n#EXTINF:10,Title\r\n/path.mp3\r\n"
        val doc = M3uCodec.parse(text)
        assert(doc.entries.size == 1)
    }

    @Test
    fun `parse empty returns no entries`() {
        assert(M3uCodec.parse("").entries.isEmpty())
    }
}
