package com.zonehunterx.kaanch.data.repo

import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.db.SongUserEntity

/** Pure song sorting used by the Songs tab and generic song collections. */
object SongSort {
    const val TITLE = "title"
    const val ARTIST = "artist"
    const val ALBUM = "album"
    const val DATE_ADDED = "dateAdded"
    const val DATE_MODIFIED = "dateModified"
    const val DURATION = "duration"
    const val SIZE = "size"
    const val PLAYS = "plays"

    val fields: List<String> = listOf(TITLE, ARTIST, ALBUM, DATE_ADDED, DATE_MODIFIED, DURATION, SIZE, PLAYS)

    fun sort(
        songs: List<SongEntity>,
        field: String,
        descending: Boolean,
        plays: Map<String, Int> = emptyMap(),
        users: Map<String, SongUserEntity> = emptyMap()
    ): List<SongEntity> {
        val comparator: Comparator<SongEntity> = when (field) {
            ARTIST -> compareBy<SongEntity>({ it.artist.lowercase() }, { it.album.lowercase() }, { it.disc }, { it.track }, { it.title.lowercase() })
            ALBUM -> compareBy<SongEntity>({ it.album.lowercase() }, { it.disc }, { it.track }, { it.title.lowercase() })
            DATE_ADDED -> compareBy<SongEntity> { it.dateAdded }.thenBy { it.title.lowercase() }
            DATE_MODIFIED -> compareBy<SongEntity> { it.dateModified }.thenBy { it.title.lowercase() }
            DURATION -> compareBy<SongEntity> { it.durationMs }.thenBy { it.title.lowercase() }
            SIZE -> compareBy<SongEntity> { it.sizeBytes }.thenBy { it.title.lowercase() }
            PLAYS -> compareBy<SongEntity> { plays[it.key] ?: 0 }.thenBy { users[it.key]?.favorite == true }.thenBy { it.title.lowercase() }
            else -> compareBy<SongEntity> { it.title.lowercase() }.thenBy { it.artist.lowercase() }
        }
        return songs.sortedWith(if (descending) comparator.reversed() else comparator)
    }

    /** Groups songs by the first letter of the given key for fast scrolling. */
    fun letterOf(song: SongEntity, field: String): Char {
        val text = when (field) {
            ARTIST -> song.artist
            ALBUM -> song.album
            else -> song.title
        }.trim().ifBlank { song.title.ifBlank { song.fileName } }
        val c = text.firstOrNull()?.uppercaseChar() ?: return '#'
        return if (c in 'A'..'Z') c else '#'
    }
}
