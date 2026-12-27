package com.zonehunterx.kaanch.data.media

import android.net.Uri
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.prefs.Settings

/** A scanned or parsed audio file before it is written to Room. */
data class ScannedSong(
    val key: String,
    val mediaId: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val albumArtist: String,
    val album: String,
    val albumId: Long,
    val genre: String,
    val composer: String,
    val year: Int,
    val track: Int,
    val disc: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val mime: String,
    val bitrate: Int,
    val sampleRate: Int,
    val folder: String,
    val fileName: String,
    val dateAdded: Long,
    val dateModified: Long,
    val replayTrackDb: Float?,
    val replayAlbumDb: Float?
) {
    fun toEntity(present: Boolean = true): SongEntity = SongEntity(
        key = key, mediaId = mediaId, uri = uri, title = title, artist = artist,
        albumArtist = albumArtist, album = album, albumId = albumId, genre = genre,
        composer = composer, year = year, track = track, disc = disc, durationMs = durationMs,
        sizeBytes = sizeBytes, mime = mime, bitrate = bitrate, sampleRate = sampleRate,
        folder = folder, fileName = fileName, dateAdded = dateAdded, dateModified = dateModified,
        replayTrackDb = replayTrackDb, replayAlbumDb = replayAlbumDb, present = present
    )
}

data class ScanFilters(
    val mode: String,
    val minDurationMs: Long,
    val minSizeBytes: Long,
    val includeFolders: List<String>,
    val excludeFolders: List<String>
) {
    /** [folder] is a relative folder path; prefix matching ignores a leading slash. */
    fun accepts(durationMs: Long, sizeBytes: Long, folder: String): Boolean {
        if (durationMs < minDurationMs) return false
        if (minSizeBytes > 0 && sizeBytes < minSizeBytes) return false
        val normalized = normalizeFolder(folder)
        if (excludeFolders.any { normalized.startsWith(it) }) return false
        if (includeFolders.isNotEmpty() && includeFolders.none { normalized.startsWith(it) }) return false
        return true
    }

    companion object {
        val AUDIO_EXTENSIONS = setOf(
            "mp3", "m4a", "m4b", "aac", "flac", "wav", "wave", "ogg", "oga", "opus", "mka", "wma", "mp4", "3gp", "amr"
        )

        fun isAudioFile(name: String, mime: String?): Boolean {
            if (!mime.isNullOrBlank() && mime.startsWith("audio/")) return true
            val ext = name.substringAfterLast('.', "").lowercase()
            return ext in AUDIO_EXTENSIONS
        }

        fun audioMime(fileName: String, fallback: String?): String {
            if (!fallback.isNullOrBlank() && fallback.startsWith("audio/")) return fallback
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "audio/*"
        }

        fun normalizeFolder(folder: String): String {
            var f = folder.replace('\\', '/').trim()
            while (f.startsWith("/")) f = f.drop(1)
            if (f.isNotEmpty() && !f.endsWith("/")) f += "/"
            return f
        }

        fun keyFor(folder: String, fileName: String, sizeBytes: Long): String =
            "${normalizeFolder(folder)}$fileName|$sizeBytes"

        /** "primary:Music/Rock" -> "Music/Rock/" */
        fun treeRelativePath(treeUri: String): String {
            val decoded = runCatching { Uri.decode(treeUri) }.getOrDefault(treeUri)
            val marker = "/tree/"
            val docId = if (decoded.contains(marker)) decoded.substringAfter(marker).substringBefore('/') else decoded
            val path = if (docId.contains(':')) docId.substringAfter(':') else docId
            return normalizeFolder(path)
        }

        fun folderDisplayName(uri: String): String {
            val rel = treeRelativePath(uri).trimEnd('/')
            if (rel.isEmpty()) return "/"
            return rel.substringAfterLast('/')
        }

        fun from(settings: Settings, rules: List<Pair<String, Boolean>>): ScanFilters {
            val include = rules.filter { it.second }.map { treeRelativePath(it.first) }.distinct()
            val exclude = rules.filter { !it.second }.map { treeRelativePath(it.first) }.distinct()
            return ScanFilters(
                mode = settings.str("scan.mode"),
                minDurationMs = settings.int("scan.minSeconds") * 1000L,
                minSizeBytes = settings.int("scan.minKB") * 1024L,
                includeFolders = include,
                excludeFolders = exclude
            )
        }
    }
}
