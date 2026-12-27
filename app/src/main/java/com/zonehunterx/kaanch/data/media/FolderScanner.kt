package com.zonehunterx.kaanch.data.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.db.SongDao
import com.zonehunterx.kaanch.data.db.SongEntity
import kotlinx.coroutines.withContext
import java.util.ArrayDeque

/**
 * Walks Storage Access Framework trees directly (so .nomedia folders are included), reads tags
 * with MediaMetadataRetriever and caches unchanged files by (key, size, modified).
 */
class FolderScanner(private val context: Context, private val songDao: SongDao) {

    suspend fun scan(
        treeUris: List<String>,
        filters: ScanFilters,
        progress: (Int) -> Unit = {},
        isActive: () -> Boolean = { true }
    ): ScanResult = withContext(AppDispatchers.io) {
        val resolver = context.contentResolver
        val existingByKey = songDao.getAll().filter { it.mediaId == 0L }.associateBy { it.key }
        val seen = HashSet<String>()
        val upserts = ArrayList<SongEntity>()
        var added = 0
        var updated = 0
        var broken = 0
        var total = 0
        var cancelled = false

        val pending = ArrayDeque<Pair<String, String>>()
        for (tree in treeUris) {
            val rootDoc = runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(tree)) }.getOrNull() ?: continue
            val rootFolder = ScanFilters.treeRelativePath(tree)
            if (filters.excludeFolders.any { rootFolder.startsWith(it) }) continue
            pending.add(tree to rootDoc)
        }

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        while (pending.isNotEmpty() && !cancelled) {
            val (treeUri, dirDocId) = pending.removeFirst()
            val tree = Uri.parse(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, dirDocId)
            val cursor = try {
                resolver.query(childrenUri, projection, null, null, null)
            } catch (t: Throwable) {
                CrashLog.log("FolderScanner", "Cannot list $childrenUri", t)
                null
            } ?: continue
            cursor.use { c ->
                while (c.moveToNext()) {
                    if (!isActive()) {
                        cancelled = true
                        break
                    }
                    val docId = c.getString(0) ?: continue
                    val name = c.getString(1) ?: continue
                    val mime = if (c.isNull(2)) "" else c.getString(2).orEmpty()
                    val size = if (c.isNull(3)) 0L else c.getLong(3)
                    val modified = if (c.isNull(4)) 0L else c.getLong(4)
                    val folder = ScanFilters.normalizeFolder(docId.substringAfter(':', docId))
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (filters.excludeFolders.none { folder.startsWith(it) }) pending.add(treeUri to docId)
                        continue
                    }
                    if (!ScanFilters.isAudioFile(name, mime)) continue
                    try {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(tree, docId)
                        val fileFolder = folder.trimEnd('/').substringBeforeLast('/', missingDelimiterValue = "")
                        val folderPath = if (fileFolder.isEmpty()) "" else "$fileFolder/"
                        val key = ScanFilters.keyFor(folderPath, name, size)
                        val old = existingByKey[key]
                        if (old != null && old.present && old.sizeBytes == size && old.dateModified == modified) {
                            if (filters.accepts(old.durationMs, old.sizeBytes, old.folder)) seen += key
                            continue
                        }
                        val scanned = readMetadata(docUri, name, mime, size, modified, key, folderPath) ?: run {
                            broken++
                            null
                        } ?: continue
                        if (!filters.accepts(scanned.durationMs, scanned.sizeBytes, scanned.folder)) continue
                        seen += key
                        upserts += scanned.toEntity()
                        total++
                        if (old == null) added++ else updated++
                        if (upserts.size >= 100) {
                            songDao.upsertAll(upserts)
                            upserts.clear()
                        }
                        if (total % 50 == 0) progress(total)
                    } catch (t: Throwable) {
                        broken++
                        CrashLog.log("FolderScanner", "Skipped $name", t)
                    }
                }
            }
        }
        if (upserts.isNotEmpty()) songDao.upsertAll(upserts)
        val treePrefixes = treeUris.toList()
        val missing = existingByKey.values
            .filter { it.key !in seen && treePrefixes.any { prefix -> it.uri.startsWith(prefix) } }
            .map { it.key }
        missing.chunked(500).forEach { songDao.markMissing(it) }
        progress(total)
        ScanResult(added = added, updated = updated, removed = missing.size, skippedBroken = broken, total = total, cancelled = cancelled)
    }

    private fun readMetadata(
        uri: Uri, name: String, mime: String, size: Long, modified: Long, key: String, folder: String
    ): ScannedSong? {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: return null
            if (duration <= 0) return null
            fun meta(key: String): String =
                runCatching { retriever.extractMetadata(key) }.getOrNull()?.trim().orEmpty()

            val title = meta(MediaMetadataRetriever.METADATA_KEY_TITLE).ifBlank { name.substringBeforeLast('.') }
            val artist = meta(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val albumArtist = meta(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST).ifBlank { artist }
            val year = meta(MediaMetadataRetriever.METADATA_KEY_YEAR).take(4).toIntOrNull() ?: 0
            val track = meta(MediaMetadataRetriever.METADATA_KEY_TRACK).substringBefore('/').toIntOrNull() ?: 0
            val disc = meta(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER).substringBefore('/').toIntOrNull() ?: 0
            val gain = TagReader.readReplayGain(context, uri)
            return ScannedSong(
                key = key,
                mediaId = 0L,
                uri = uri.toString(),
                title = title,
                artist = artist,
                albumArtist = albumArtist,
                album = meta(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                albumId = 0L,
                genre = meta(MediaMetadataRetriever.METADATA_KEY_GENRE),
                composer = meta(MediaMetadataRetriever.METADATA_KEY_COMPOSER),
                year = year,
                track = track,
                disc = disc,
                durationMs = duration,
                sizeBytes = size,
                mime = ScanFilters.audioMime(name, mime),
                bitrate = meta(MediaMetadataRetriever.METADATA_KEY_BITRATE).toIntOrNull() ?: 0,
                sampleRate = meta(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE).toIntOrNull() ?: 0,
                folder = folder,
                fileName = name,
                dateAdded = if (modified > 0) modified else System.currentTimeMillis(),
                dateModified = modified,
                replayTrackDb = gain.first,
                replayAlbumDb = gain.second
            )
        } catch (t: Throwable) {
            CrashLog.log("FolderScanner", "Metadata read failed for $uri", t)
            return null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
