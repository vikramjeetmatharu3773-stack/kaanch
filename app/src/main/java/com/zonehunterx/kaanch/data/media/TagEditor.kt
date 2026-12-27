package com.zonehunterx.kaanch.data.media

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import com.kyant.taglib.Picture
import com.kyant.taglib.TagLib
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.db.SongEntity
import kotlinx.coroutines.withContext
import java.io.File

/** Null fields mean "leave unchanged"; an empty string clears a text tag. */
data class TagEdits(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val albumArtist: String? = null,
    val genre: String? = null,
    val composer: String? = null,
    val year: Int? = null,
    val track: Int? = null,
    val disc: Int? = null,
    val lyrics: String? = null,
    val cover: ByteArray? = null,
    val coverMime: String? = null,
    val removeCover: Boolean = false
) {
    override fun equals(other: Any?): Boolean = this === other
    override fun hashCode(): Int = System.identityHashCode(this)
}

data class TagWriteOutcome(
    val editedKeys: List<String>,
    val failedKeys: List<String>,
    val pendingConfirmation: IntentSender? = null,
    val remaining: List<SongEntity> = emptyList()
)

/**
 * Edits tags and covers on a copy, verifies the copy, then writes it back to the original file
 * while keeping a backup of the original bytes. MediaStore writes always go through the system
 * write request on Android 11+, and through RecoverableSecurityException on Android 10.
 */
class TagEditor(private val context: Context) {

    private fun mediaUri(song: SongEntity): Uri =
        ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, song.mediaId)

    /** System write-request dialog for MediaStore files (Android 11+). Null when nothing is needed. */
    fun requestWrite(songs: List<SongEntity>): IntentSender? {
        if (Build.VERSION.SDK_INT < 30) return null
        val uris = songs.filter { it.mediaId > 0 }.map { mediaUri(it) }
        if (uris.isEmpty()) return null
        return runCatching { MediaStore.createWriteRequest(context.contentResolver, uris).intentSender }
            .onFailure { CrashLog.log("TagEditor", "createWriteRequest failed", it) }
            .getOrNull()
    }

    suspend fun write(songs: List<SongEntity>, edits: TagEdits): TagWriteOutcome = withContext(AppDispatchers.io) {
        val edited = mutableListOf<String>()
        val failed = mutableListOf<String>()
        songs.forEachIndexed { index, song ->
            try {
                if (editOne(song, edits)) edited += song.key else failed += song.key
            } catch (e: RecoverableSecurityException) {
                return@withContext TagWriteOutcome(
                    edited, failed, e.userAction.actionIntent.intentSender, songs.drop(index)
                )
            } catch (t: Throwable) {
                CrashLog.log("TagEditor", "edit failed for ${song.key}", t)
                failed += song.key
            }
        }
        TagWriteOutcome(edited, failed)
    }

    private fun editOne(song: SongEntity, edits: TagEdits): Boolean {
        val resolver = context.contentResolver
        val uri = Uri.parse(song.uri)
        val dir = File(context.cacheDir, "tagedit").apply { mkdirs() }
        val stamp = System.nanoTime()
        val copy = File(dir, "copy-$stamp.tmp")
        val backup = File(dir, "backup-$stamp.tmp")
        try {
            resolver.openInputStream(uri)?.use { input -> copy.outputStream().use { input.copyTo(it) } } ?: return false
            if (copy.length() == 0L) return false
            copy.copyTo(backup, overwrite = true)

            if (!applyOnCopy(copy, edits)) return false
            val verified = runCatching {
                ParcelFileDescriptor.open(copy, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    TagLib.getMetadata(pfd.dup().detachFd(), false) != null
                }
            }.getOrDefault(false)
            if (!verified) return false

            val written = runCatching {
                resolver.openOutputStream(uri, "wt")?.use { out ->
                    copy.inputStream().use { it.copyTo(out) }
                    out.flush()
                }
                true
            }.getOrElse { error ->
                if (error is RecoverableSecurityException || error is SecurityException) throw error
                CrashLog.log("TagEditor", "write-back failed for $uri", error)
                false
            }
            if (!written) {
                restore(uri, backup)
                return false
            }
            // Verify the original still opens; restore the untouched backup when it does not.
            val originalOk = runCatching {
                resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    TagLib.getMetadata(pfd.dup().detachFd(), false) != null
                } == true
            }.getOrDefault(false)
            if (!originalOk) {
                restore(uri, backup)
                return false
            }
            return true
        } finally {
            copy.delete()
            backup.delete()
        }
    }

    private fun restore(uri: Uri, backup: File) {
        runCatching {
            if (backup.length() == 0L) return@runCatching
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                backup.inputStream().use { it.copyTo(out) }
                out.flush()
            }
        }.onFailure { CrashLog.log("TagEditor", "restore failed for $uri", it) }
    }

    private fun applyOnCopy(file: File, edits: TagEdits): Boolean {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_WRITE).use { pfd ->
            val metadata = runCatching { TagLib.getMetadata(pfd.dup().detachFd(), true) }.getOrNull() ?: return false
            val map = HashMap(metadata.propertyMap)

            fun put(key: String, value: String?) {
                if (value == null) return
                if (value.isBlank()) map.remove(key) else map[key] = arrayOf(value)
            }
            put("TITLE", edits.title)
            put("ARTIST", edits.artist)
            put("ALBUM", edits.album)
            put("ALBUMARTIST", edits.albumArtist)
            put("GENRE", edits.genre)
            put("COMPOSER", edits.composer)
            put("LYRICS", edits.lyrics)
            edits.year?.let { if (it > 0) map["DATE"] = arrayOf(it.toString()) else map.remove("DATE") }
            edits.track?.let { if (it > 0) map["TRACKNUMBER"] = arrayOf(it.toString()) else map.remove("TRACKNUMBER") }
            edits.disc?.let { if (it > 0) map["DISCNUMBER"] = arrayOf(it.toString()) else map.remove("DISCNUMBER") }

            val savedMap = runCatching { TagLib.savePropertyMap(pfd.dup().detachFd(), map) }.getOrDefault(false)
            if (!savedMap) return false

            if (edits.cover != null || edits.removeCover) {
                val pictures = metadata.pictures.filter { it.pictureType != "Front Cover" }.toMutableList()
                if (edits.cover != null) {
                    pictures.add(
                        0,
                        Picture(
                            data = edits.cover,
                            description = "Front Cover",
                            pictureType = "Front Cover",
                            mimeType = edits.coverMime ?: "image/jpeg"
                        )
                    )
                }
                val savedPictures = runCatching {
                    TagLib.savePictures(pfd.dup().detachFd(), pictures.toTypedArray())
                }.getOrDefault(false)
                if (!savedPictures) return false
            }
            return true
        }
    }
}
