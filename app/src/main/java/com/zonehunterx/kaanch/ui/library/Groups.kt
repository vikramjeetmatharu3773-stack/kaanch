package com.zonehunterx.kaanch.ui.library

import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.media.ArtistSplitter
import com.zonehunterx.kaanch.data.media.ScanFilters
import com.zonehunterx.kaanch.data.prefs.Settings

/** Grouping of library songs for browse lists. Pure so the grouping rules can be unit tested. */
object SongGroups {
    const val UNKNOWN = "\u0000unknown"

    val fields: List<String> = listOf("album", "artist", "albumArtist", "genre", "composer", "year", "folder")

    fun valuesFor(song: SongEntity, field: String, settings: Settings, split: Boolean = true): List<String> {
        val splitEnabled = settings.bool("tags.splitEnabled")
        val separators = settings.separators()
        val exceptions = settings.exceptions()
        val raw = when (field) {
            "album" -> listOf(song.album)
            "artist" -> if (splitEnabled && split) ArtistSplitter.split(song.artist, true, separators, exceptions)
            else listOf(song.artist)
            "albumArtist" -> listOf(song.albumArtist)
            "genre" -> listOf(song.genre)
            "composer" -> listOf(song.composer)
            "year" -> listOf(if (song.year > 0) song.year.toString() else "")
            "folder" -> listOf(ScanFilters.normalizeFolder(song.folder))
            else -> listOf(song.title)
        }
        val cleaned = raw.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return cleaned.ifEmpty { listOf(UNKNOWN) }
    }

    fun grouping(songs: List<SongEntity>, field: String, settings: Settings): List<Pair<String, List<SongEntity>>> {
        val map = HashMap<String, MutableList<SongEntity>>()
        for (song in songs) {
            for (value in valuesFor(song, field, settings)) {
                map.getOrPut(value) { ArrayList() }.add(song)
            }
        }
        val comparator: Comparator<Pair<String, List<SongEntity>>> = when (field) {
            "year" -> compareByDescending { it.first.toIntOrNull() ?: -1 }
            else -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.first }
        }
        return map.entries.map { it.key to it.value.toList() }.sortedWith(comparator)
    }

    fun songsFor(songs: List<SongEntity>, field: String, value: String, settings: Settings): List<SongEntity> =
        songs.filter { value in valuesFor(it, field, settings) }

    /** Human readable label; [unknownLabel] is used for the sentinel group. */
    fun label(field: String, value: String, unknownLabel: String): String = when {
        value == UNKNOWN -> unknownLabel
        field == "folder" -> value.trimEnd('/').ifEmpty { "/" }
        else -> value
    }

    /** Representative song (for artwork) for a group. */
    fun artSong(songs: List<SongEntity>): SongEntity? = songs.firstOrNull { it.albumId > 0 } ?: songs.firstOrNull()
}
