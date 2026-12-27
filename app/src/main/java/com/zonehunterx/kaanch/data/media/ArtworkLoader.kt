package com.zonehunterx.kaanch.data.media

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.db.SongEntity
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import kotlin.math.max

/**
 * Resolves album artwork from MediaStore thumbnails first and falls back to embedded cover art
 * extracted through TagLib and cached in cacheDir/artwork.
 */
class ArtworkLoader(private val context: Context) {
    private val dir: File = File(context.cacheDir, "artwork").apply { mkdirs() }
    private val memory = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    private fun cacheFile(key: String): File = File(dir, Integer.toHexString(key.hashCode()) + ".img")

    private fun albumArtUri(albumId: Long): Uri =
        ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)

    private fun hasAlbumArt(uri: Uri): Boolean = runCatching {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
    }.getOrDefault(false)

    private fun extractEmbedded(song: SongEntity): File? {
        val file = cacheFile(song.key)
        if (file.exists() && file.length() > 0) return file
        val cover = TagReader.readCover(context, Uri.parse(song.uri)) ?: return null
        return runCatching {
            file.writeBytes(cover.bytes)
            file
        }.getOrNull()
    }

    /** Returns something Coil can load: a file or a content URI, or null when there is no artwork. */
    suspend fun resolve(song: SongEntity): Any? = withContext(AppDispatchers.io) {
        val cached = cacheFile(song.key)
        if (cached.exists() && cached.length() > 0) return@withContext cached
        if (song.albumId > 0) {
            val albumUri = albumArtUri(song.albumId)
            if (hasAlbumArt(albumUri)) return@withContext albumUri
        }
        extractEmbedded(song)
    }

    private fun decodeSampled(open: () -> InputStream?): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val largest = max(bounds.outWidth, bounds.outHeight)
        while (largest / sample > 640) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return open()?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun decodeModel(model: Any?): Bitmap? = when (model) {
        is File -> decodeSampled { runCatching { model.inputStream() }.getOrNull() }
        is Uri -> decodeSampled { runCatching { context.contentResolver.openInputStream(model) }.getOrNull() }
        else -> null
    }

    suspend fun loadBitmap(song: SongEntity): Bitmap? = withContext(AppDispatchers.io) {
        memory.get(song.key)?.let { return@withContext it }
        var model = resolve(song)
        var bitmap = decodeModel(model)
        if (bitmap == null && model is Uri) {
            cacheFile(song.key).delete()
            model = extractEmbedded(song)
            bitmap = decodeModel(model)
        }
        if (bitmap != null) memory.put(song.key, bitmap)
        bitmap
    }

    fun cachedBitmap(song: SongEntity): Bitmap? = memory.get(song.key)

    suspend fun clear() = withContext(AppDispatchers.io) {
        memory.evictAll()
        runCatching { dir.listFiles()?.forEach { it.delete() } }
    }

    fun logFailure(message: String, error: Throwable) = CrashLog.log("ArtworkLoader", message, error)
}
