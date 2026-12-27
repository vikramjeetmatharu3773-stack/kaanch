package com.zonehunterx.kaanch.data.repo

import android.content.Context
import android.net.Uri
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.data.db.MusicDatabase
import com.zonehunterx.kaanch.data.db.PlaylistEntity
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.media.TagReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SearchResults(
    val songs: List<SongEntity> = emptyList(),
    val playlists: List<PlaylistEntity> = emptyList()
)

/** Instant search over title, artist, album, file name, playlist names and embedded lyrics. */
class SearchRepository(
    private val context: Context,
    private val db: MusicDatabase,
    private val scope: CoroutineScope
) {
    private val songDao = db.songDao()
    private val playlistDao = db.playlistDao()

    private val _lyricsIndex = MutableStateFlow<Map<String, String>>(emptyMap())
    val lyricsIndex: StateFlow<Map<String, String>> = _lyricsIndex.asStateFlow()
    private var warming = false

    /** Reads embedded lyrics in the background so search can match them on this device. */
    fun warmLyricsIndex(force: Boolean = false) {
        if (warming && !force) return
        warming = true
        scope.launch(AppDispatchers.io) {
            val existing = _lyricsIndex.value.toMutableMap()
            val songs = songDao.getPresent()
            if (force) existing.clear()
            for (song in songs) {
                if (existing.containsKey(song.key)) continue
                val lyrics = runCatching { TagReader.readLyrics(context, Uri.parse(song.uri)) }.getOrNull()
                existing[song.key] = lyrics.orEmpty()
                if (existing.size % 25 == 0) _lyricsIndex.value = existing.toMap()
            }
            _lyricsIndex.value = existing.toMap()
            warming = false
        }
    }

    fun search(query: String, songs: List<SongEntity>, playlists: List<PlaylistEntity>): SearchResults =
        searchWithIndex(query, songs, playlists, _lyricsIndex.value)

    companion object {
        fun searchWithIndex(
            query: String,
            songs: List<SongEntity>,
            playlists: List<PlaylistEntity>,
            lyrics: Map<String, String>
        ): SearchResults {
            val tokens = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (tokens.isEmpty()) return SearchResults()
            val matchedSongs = songs.filter { song ->
                val base = buildString {
                    append(song.title).append(' ').append(song.artist).append(' ')
                    append(song.album).append(' ').append(song.fileName).append(' ')
                    append(song.albumArtist).append(' ').append(song.genre).append(' ')
                    append(lyrics[song.key].orEmpty())
                }.lowercase()
                tokens.all { base.contains(it) }
            }
            val matchedPlaylists = playlists.filter { playlist ->
                val name = playlist.name.lowercase()
                tokens.all { name.contains(it) }
            }
            return SearchResults(matchedSongs, matchedPlaylists)
        }
    }
}
