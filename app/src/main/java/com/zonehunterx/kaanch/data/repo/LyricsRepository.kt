package com.zonehunterx.kaanch.data.repo

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.media.TagReader
import com.zonehunterx.kaanch.data.prefs.SettingsStore
import kotlinx.coroutines.withContext

data class LyricsResult(
    val document: LrcDocument? = null,
    val source: String = "none",
    val raw: String = ""
)

/** Loads lyrics from a sidecar .lrc file first (when enabled) and falls back to embedded tags. */
class LyricsRepository(
    private val context: Context,
    private val settingsStore: SettingsStore
) {
    suspend fun load(song: SongEntity): LyricsResult = withContext(AppDispatchers.io) {
        val preferSidecar = runCatching { settingsStore.current().bool("lyrics.preferSidecar") }.getOrDefault(true)
        if (preferSidecar) {
            readSidecar(song)?.let { return@withContext LyricsResult(LrcParser.parse(it), "sidecar", it) }
        }
        val embedded = TagReader.readLyrics(context, Uri.parse(song.uri))
        if (!embedded.isNullOrBlank()) return@withContext LyricsResult(LrcParser.parse(embedded), "embedded", embedded)
        if (!preferSidecar) {
            readSidecar(song)?.let { return@withContext LyricsResult(LrcParser.parse(it), "sidecar", it) }
        }
        LyricsResult()
    }

    private fun sidecarName(song: SongEntity): String = song.fileName.substringBeforeLast('.') + ".lrc"

    private fun readSidecar(song: SongEntity): String? {
        val treeUri = treeUriFor(song.uri)
        if (treeUri != null) {
            readSafSidecar(song, treeUri)?.let { return it }
        }
        readMediaStoreSidecar(song)?.let { return it }
        return null
    }

    private fun treeUriFor(uri: String): Uri? {
        val parsed = Uri.parse(uri)
        if (parsed.scheme != "content") return null
        if (parsed.authority != "com.android.externalstorage.documents") return null
        val parts = parsed.pathSegments
        // content://.../tree/<treeId>/document/<docId>
        val treeIndex = parts.indexOf("tree")
        if (treeIndex < 0 || treeIndex + 1 >= parts.size) return null
        val treeId = parts[treeIndex + 1]
        return DocumentsContract.buildTreeDocumentUri(parsed.authority ?: return null, treeId)
    }

    private fun readSafSidecar(song: SongEntity, tree: Uri): String? {
        val uri = Uri.parse(song.uri)
        val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull() ?: return null
        val parentId = docId.substringBeforeLast('/', missingDelimiterValue = "")
        val parentUri = if (parentId.isEmpty()) DocumentsContract.buildDocumentUriUsingTree(tree, docId)
        else DocumentsContract.buildDocumentUriUsingTree(tree, parentId)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentUri.lastPathSegment ?: docId)
        val target = sidecarName(song)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        return runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(1)
                    if (name != null && name.equals(target, ignoreCase = true)) {
                        val childDoc = c.getString(0) ?: continue
                        val childUri = DocumentsContract.buildDocumentUriUsingTree(tree, childDoc)
                        return@use context.contentResolver.openInputStream(childUri)?.bufferedReader()?.use { it.readText() }
                    }
                }
                null
            }
        }.onFailure { CrashLog.log("LyricsRepository", "SAF sidecar read failed", it) }.getOrNull()
    }

    private fun readMediaStoreSidecar(song: SongEntity): String? {
        if (song.mediaId <= 0L) return null
        val target = sidecarName(song)
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.DISPLAY_NAME)
        val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} = ?"
        return runCatching {
            context.contentResolver.query(collection, projection, selection, arrayOf(target), null)?.use { c ->
                // Prefer the row in the same folder; MediaStore does not always expose RELATIVE_PATH to queries.
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val uri = android.content.ContentUris.withAppendedId(collection, id)
                    return@use context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                null
            }
        }.onFailure { CrashLog.log("LyricsRepository", "MediaStore sidecar read failed", it) }.getOrNull()
    }
}
