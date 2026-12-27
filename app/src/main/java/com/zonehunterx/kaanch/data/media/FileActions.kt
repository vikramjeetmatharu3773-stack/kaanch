package com.zonehunterx.kaanch.data.media

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.db.SongEntity
import kotlinx.coroutines.withContext

sealed interface DeleteResult {
    data object Done : DeleteResult
    data class NeedsConfirmation(val intentSender: IntentSender) : DeleteResult
    data class Failed(val reason: String? = null) : DeleteResult
}

/** Share, delete (always through the system confirmation dialog), ringtone. */
object FileActions {

    fun shareIntent(context: Context, songs: List<SongEntity>): Intent? {
        val uris = songs.mapNotNull { runCatching { Uri.parse(it.uri) }.getOrNull() }
        if (uris.isEmpty()) return null
        val send = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = songs.first().mime.ifBlank { "audio/*" }
                putExtra(Intent.EXTRA_STREAM, uris.first())
                putExtra(Intent.EXTRA_SUBJECT, songs.first().title)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
        }
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    fun canWriteSystemSettings(context: Context): Boolean = Settings.System.canWrite(context)

    fun writeSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))

    suspend fun setAsRingtone(context: Context, song: SongEntity, type: Int = RingtoneManager.TYPE_RINGTONE): Boolean =
        withContext(AppDispatchers.io) {
            runCatching {
                val uri = Uri.parse(song.uri)
                if (song.mediaId > 0 && Build.VERSION.SDK_INT >= 30) {
                    // MediaStore only accepts ringtones it can read as the system user; the URI stays readable.
                    RingtoneManager.setActualDefaultRingtoneUri(context, type, uri)
                } else {
                    RingtoneManager.setActualDefaultRingtoneUri(context, type, uri)
                }
                true
            }.onFailure { CrashLog.log("FileActions", "set ringtone failed", it) }.getOrDefault(false)
        }

    private fun isMediaStore(song: SongEntity): Boolean = song.mediaId > 0

    suspend fun delete(context: Context, songs: List<SongEntity>): DeleteResult = withContext(AppDispatchers.io) {
        if (songs.isEmpty()) return@withContext DeleteResult.Done
        val mediaStoreSongs = songs.filter { isMediaStore(it) }
        val documentSongs = songs.filterNot { isMediaStore(it) }

        // SAF documents can be removed directly with the tree permission the user granted.
        var failed = 0
        for (song in documentSongs) {
            val ok = runCatching {
                android.provider.DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(song.uri))
            }.getOrDefault(false)
            if (!ok) failed++
        }
        if (mediaStoreSongs.isNotEmpty()) {
            val uris = mediaStoreSongs.map { ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it.mediaId) }
            if (Build.VERSION.SDK_INT >= 30) {
                val pending = runCatching { MediaStore.createDeleteRequest(context.contentResolver, uris) }.getOrNull()
                val sender = pending?.intentSender
                if (sender != null) return@withContext DeleteResult.NeedsConfirmation(sender)
            } else {
                for (uri in uris) {
                    try {
                        context.contentResolver.delete(uri, null, null)
                    } catch (e: RecoverableSecurityException) {
                        return@withContext DeleteResult.NeedsConfirmation(e.userAction.actionIntent.intentSender)
                    } catch (t: Throwable) {
                        CrashLog.log("FileActions", "delete failed for $uri", t)
                        failed++
                    }
                }
            }
        }
        if (failed == 0) DeleteResult.Done else DeleteResult.Failed("$failed")
    }
}
