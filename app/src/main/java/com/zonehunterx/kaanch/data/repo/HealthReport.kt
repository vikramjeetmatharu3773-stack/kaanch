package com.zonehunterx.kaanch.data.repo

import android.content.Context
import android.net.Uri
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.data.db.SongEntity
import kotlinx.coroutines.withContext

data class MissingMetadata(val song: SongEntity, val fields: List<String>)
data class BrokenFile(val song: SongEntity, val problem: String)

data class HealthReport(
    val missingMetadata: List<MissingMetadata> = emptyList(),
    val brokenFiles: List<BrokenFile> = emptyList(),
    val missingFiles: List<SongEntity> = emptyList(),
    val checkedFiles: Int = 0
) {
    val isHealthy: Boolean get() = missingMetadata.isEmpty() && brokenFiles.isEmpty() && missingFiles.isEmpty()
}

/** Finds songs with missing tags, songs whose files no longer open, and entries kept but not present. */
class HealthReportBuilder(private val context: Context) {

    suspend fun build(presentSongs: List<SongEntity>, missingSongs: List<SongEntity>): HealthReport = withContext(AppDispatchers.io) {
        val metadata = ArrayList<MissingMetadata>()
        val broken = ArrayList<BrokenFile>()
        val resolver = context.contentResolver
        for (song in presentSongs) {
            val fields = ArrayList<String>()
            if (song.title.isBlank()) fields += "title"
            if (song.artist.isBlank()) fields += "artist"
            if (song.album.isBlank()) fields += "album"
            if (song.year <= 0) fields += "year"
            if (song.genre.isBlank()) fields += "genre"
            if (fields.isNotEmpty()) metadata += MissingMetadata(song, fields)

            val problem = runCatching {
                if (song.durationMs <= 0L) return@runCatching "duration"
                val uri = Uri.parse(song.uri)
                val afd = resolver.openAssetFileDescriptor(uri, "r") ?: return@runCatching "cannot_open"
                afd.use { if (it.length == 0L) "empty" else null }
            }.getOrElse { "cannot_open" }
            if (problem != null) broken += BrokenFile(song, problem)
        }
        HealthReport(
            missingMetadata = metadata.sortedBy { it.song.title.lowercase() },
            brokenFiles = broken,
            missingFiles = missingSongs.sortedBy { it.title.lowercase() },
            checkedFiles = presentSongs.size
        )
    }
}
