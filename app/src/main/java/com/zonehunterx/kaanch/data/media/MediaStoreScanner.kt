package com.zonehunterx.kaanch.data.media

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.db.SongDao
import com.zonehunterx.kaanch.data.db.SongEntity
import kotlinx.coroutines.withContext

data class ScanResult(
    val added: Int = 0,
    val updated: Int = 0,
    val removed: Int = 0,
    val skippedBroken: Int = 0,
    val total: Int = 0,
    val cancelled: Boolean = false,
    val error: String? = null
)

/** Scans everything MediaStore knows about audio, skipping rows that fail the filters or throw. */
class MediaStoreScanner(private val context: Context, private val songDao: SongDao) {

    suspend fun scan(
        filters: ScanFilters,
        progress: (Int) -> Unit = {},
        isActive: () -> Boolean = { true }
    ): ScanResult = withContext(AppDispatchers.io) {
        val resolver = context.contentResolver
        val existingByKey = songDao.getAll().filter { it.mediaId > 0 }.associateBy { it.key }
        val seen = HashSet<String>()
        val upserts = ArrayList<SongEntity>()
        var added = 0
        var updated = 0
        var broken = 0
        var total = 0
        var changed = false

        val collection: Uri = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ALBUM_ARTIST,
            MediaStore.Audio.Media.GENRE,
            MediaStore.Audio.Media.COMPOSER,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.BITRATE,
            MediaStore.Audio.Media.SAMPLERATE,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED
        )

        val result = try {
            resolver.query(collection, projection, null, null, null)?.use { c ->
                val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val iAlbumArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ARTIST)
                val iGenre = c.getColumnIndexOrThrow(MediaStore.Audio.Media.GENRE)
                val iComposer = c.getColumnIndexOrThrow(MediaStore.Audio.Media.COMPOSER)
                val iYear = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val iTrack = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val iDuration = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val iSize = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val iMime = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val iBitrate = c.getColumnIndexOrThrow(MediaStore.Audio.Media.BITRATE)
                val iRate = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SAMPLERATE)
                val iPath = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
                val iName = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val iAdded = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val iModified = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)

                while (c.moveToNext()) {
                    if (!isActive()) return@use ScanResult(cancelled = true, added = added, updated = updated, total = total, skippedBroken = broken)
                    try {
                        val row = parseRow(
                            c, iId, iTitle, iArtist, iAlbum, iAlbumId, iAlbumArtist, iGenre, iComposer,
                            iYear, iTrack, iDuration, iSize, iMime, iBitrate, iRate, iPath, iName,
                            iAdded, iModified
                        )
                        total++
                        if (!filters.accepts(row.durationMs, row.sizeBytes, row.folder)) continue
                        seen += row.key
                        val old = existingByKey[row.key]
                        if (old != null && old.present && old.dateModified == row.dateModified && old.sizeBytes == row.sizeBytes) {
                            continue
                        }
                        val gain = TagReader.readReplayGain(context, Uri.parse(row.uri))
                        upserts += row.copy(replayTrackDb = gain.first, replayAlbumDb = gain.second).toEntity()
                        if (old == null) added++ else updated++
                        if (upserts.size >= 200) {
                            songDao.upsertAll(upserts)
                            upserts.clear()
                            changed = true
                        }
                        if (total % 200 == 0) progress(total)
                    } catch (t: Throwable) {
                        broken++
                        CrashLog.log("MediaStoreScanner", "Skipped a MediaStore row", t)
                    }
                }
                null
            }
        } catch (t: Throwable) {
            CrashLog.log("MediaStoreScanner", "MediaStore query failed", t)
            if (t is SecurityException) {
                return@withContext ScanResult(error = "permission")
            }
            ScanResult(error = "query")
        }
        if (result != null) return@withContext result

        if (upserts.isNotEmpty()) {
            songDao.upsertAll(upserts)
            changed = true
        }
        val missing = existingByKey.keys.filter { it !in seen }
        if (missing.isNotEmpty()) {
            missing.chunked(500).forEach { songDao.markMissing(it) }
            changed = true
        }
        // Any row that is present but was filtered out by include rules must also be reconciled.
        val stalePresent = existingByKey.values.filter { it.present && it.key !in seen && it.key !in missing }
        if (stalePresent.isNotEmpty()) {
            stalePresent.map { it.key }.chunked(500).forEach { songDao.markMissing(it) }
        }
        progress(total)
        ScanResult(added = added, updated = updated, removed = missing.size, skippedBroken = broken, total = total)
            .also { if (changed) Unit }
    }

    private fun parseRow(
        c: Cursor, iId: Int, iTitle: Int, iArtist: Int, iAlbum: Int, iAlbumId: Int, iAlbumArtist: Int,
        iGenre: Int, iComposer: Int, iYear: Int, iTrack: Int, iDuration: Int, iSize: Int, iMime: Int,
        iBitrate: Int, iRate: Int, iPath: Int, iName: Int, iAdded: Int, iModified: Int
    ): ScannedSong {
        val id = c.getLong(iId)
        val name = c.getString(iName) ?: "track-$id"
        val folder = ScanFilters.normalizeFolder(c.getString(iPath).orEmpty())
        val size = c.getLong(iSize)
        val title = c.getString(iTitle)?.takeIf { it.isNotBlank() } ?: name.substringBeforeLast('.')
        val artist = c.getString(iArtist).orEmpty().let { if (it == "<unknown>") "" else it }
        val albumArtist = c.getString(iAlbumArtist).orEmpty().let { if (it == "<unknown>") "" else it }.ifBlank { artist }
        val uri = android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
        return ScannedSong(
            key = ScanFilters.keyFor(folder, name, size),
            mediaId = id,
            uri = uri.toString(),
            title = title,
            artist = artist,
            albumArtist = albumArtist,
            album = c.getString(iAlbum).orEmpty().let { if (it == "<unknown>") "" else it },
            albumId = c.getLong(iAlbumId),
            genre = c.getString(iGenre).orEmpty().let { if (it == "<unknown>") "" else it },
            composer = c.getString(iComposer).orEmpty().let { if (it == "<unknown>") "" else it },
            year = c.getInt(iYear),
            track = c.getInt(iTrack),
            disc = 0,
            durationMs = c.getLong(iDuration),
            sizeBytes = size,
            mime = ScanFilters.audioMime(name, c.getString(iMime)),
            bitrate = c.getInt(iBitrate),
            sampleRate = c.getInt(iRate),
            folder = folder,
            fileName = name,
            dateAdded = c.getLong(iAdded) * 1000L,
            dateModified = c.getLong(iModified) * 1000L,
            replayTrackDb = null,
            replayAlbumDb = null
        )
    }
}
