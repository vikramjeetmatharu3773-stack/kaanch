package com.zonehunterx.kaanch.data.media

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.kyant.taglib.TagLib
import com.zonehunterx.kaanch.core.CrashLog

/** Raw tag access through TagLib. Every call is guarded because native code may reject a file format. */
object TagReader {
    data class Cover(val bytes: ByteArray, val mime: String)

    private fun <T> withFd(context: Context, uri: Uri, mode: String, block: (Int) -> T): T? = try {
        context.contentResolver.openFileDescriptor(uri, mode)?.use { pfd ->
            block(pfd.dup().detachFd())
        }
    } catch (t: Throwable) {
        CrashLog.log("TagReader", "TagLib call failed for $uri", t)
        null
    }

    private fun parseDb(values: Array<String>?): Float? {
        val text = values?.firstOrNull() ?: return null
        val match = Regex("[-+]?\\d+(?:\\.\\d+)?").find(text) ?: return null
        val value = match.value.toFloatOrNull() ?: return null
        return if (value.isFinite() && value > -80f && value < 60f) value else null
    }

    fun readReplayGain(context: Context, uri: Uri): Pair<Float?, Float?> =
        withFd(context, uri, "r") { fd ->
            val track = parseDb(runCatching { TagLib.getMetadataPropertyValues(fd, "REPLAYGAIN_TRACK_GAIN") }.getOrNull())
            val album = parseDb(runCatching { TagLib.getMetadataPropertyValues(fd, "REPLAYGAIN_ALBUM_GAIN") }.getOrNull())
            track to album
        } ?: (null to null)

    fun readPeaks(context: Context, uri: Uri): Pair<Float?, Float?> =
        withFd(context, uri, "r") { fd ->
            val track = parseDb(runCatching { TagLib.getMetadataPropertyValues(fd, "REPLAYGAIN_TRACK_PEAK") }.getOrNull())
            val album = parseDb(runCatching { TagLib.getMetadataPropertyValues(fd, "REPLAYGAIN_ALBUM_PEAK") }.getOrNull())
            track to album
        } ?: (null to null)

    fun readLyrics(context: Context, uri: Uri): String? =
        withFd(context, uri, "r") { fd ->
            val values = runCatching { TagLib.getMetadataPropertyValues(fd, "LYRICS") }.getOrNull()
                ?: runCatching { TagLib.getMetadataPropertyValues(fd, "UNSYNCEDLYRICS") }.getOrNull()
            values?.firstOrNull { it.isNotBlank() }
        }

    fun readCover(context: Context, uri: Uri): Cover? =
        withFd(context, uri, "r") { fd ->
            val picture = runCatching { TagLib.getFrontCover(fd) }.getOrNull()
            if (picture != null && picture.data.isNotEmpty()) {
                Cover(picture.data, picture.mimeType.ifBlank { "image/jpeg" })
            } else {
                null
            }
        }
}
