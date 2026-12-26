package com.zonehunterx.kaanch.data

import android.content.Context
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val folder: String
)

object SongRepository {
    suspend fun scan(context: Context): List<Song> = withContext(Dispatchers.IO) {
        runCatching { query(context) }
            .onFailure { Log.e("Kaanch", "Scan failed", it) }
            .getOrDefault(emptyList())
    }

    private fun query(context: Context): List<Song> {
        val columns = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.RELATIVE_PATH
        )
        val where = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val songs = mutableListOf<Song>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            columns,
            where,
            arrayOf("30000"),
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                songs += Song(
                    id = cursor.getLong(0),
                    title = cursor.getString(1) ?: "Unknown title",
                    artist = cursor.getString(2) ?: "Unknown artist",
                    album = cursor.getString(3) ?: "Unknown album",
                    durationMs = cursor.getLong(4),
                    folder = cursor.getString(5).orEmpty()
                )
            }
        }
        return songs
    }
}
