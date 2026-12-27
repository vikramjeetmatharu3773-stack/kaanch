package com.zonehunterx.kaanch.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.media.DeleteResult
import com.zonehunterx.kaanch.data.media.FileActions
import com.zonehunterx.kaanch.data.repo.SmartRules
import com.zonehunterx.kaanch.playback.addToQueue
import com.zonehunterx.kaanch.playback.clearQueue
import com.zonehunterx.kaanch.playback.playInOrder
import com.zonehunterx.kaanch.playback.playNext
import com.zonehunterx.kaanch.playback.playQueue
import com.zonehunterx.kaanch.playback.playShuffled
import com.zonehunterx.kaanch.ui.component.RowSwipeKind
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// ---- Scanning and folders ----

fun MusicViewModel.scanNow() = library.triggerScan()

fun MusicViewModel.cancelScan() = library.cancelScan()

fun MusicViewModel.addFolder(uri: String, include: Boolean = true) {
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { library.addFolderRule(uri, include) } }
            .onSuccess {
                notify(R.string.msg_folder_added)
                if (settings.value.str("scan.mode") == "folders") library.triggerScan()
            }
            .onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.addIncludeAndExclude(includeUri: String?, excludeUri: String?) {
    scope.launch {
        runCatching {
            withContext(AppDispatchers.IO) {
                if (!includeUri.isNullOrBlank()) library.addFolderRule(includeUri, true)
                if (!excludeUri.isNullOrBlank()) library.addFolderRule(excludeUri, false)
            }
        }.onSuccess { notify(R.string.msg_folder_added) }.onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.removeRule(ruleId: Long, uri: String) {
    scope.launch {
        runCatching {
            withContext(AppDispatchers.IO) {
                library.rules.value.firstOrNull { it.id == ruleId }?.let { library.removeFolderRule(it) }
            }
        }.onSuccess { notify(R.string.msg_folder_removed) }
    }
}

fun MusicViewModel.setScanMode(mode: String) {
    setSetting("scan.mode", mode)
    library.triggerScan()
}

// ---- Files: share, delete (always via system dialog), ringtone ----

fun MusicViewModel.shareSongs(context: Context, songs: List<SongEntity>) {
    if (songs.isEmpty()) return
    val intent = FileActions.shareIntent(context, songs) ?: run {
        notify(R.string.msg_share_unavailable)
        return
    }
    runCatching { context.startActivity(if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) else intent) }
        .onFailure { notify(R.string.msg_share_unavailable) }
}

suspend fun MusicViewModel.deleteSongs(songs: List<SongEntity>): DeleteResult {
    val result = withContext(AppDispatchers.IO) { FileActions.delete(app, songs) }
    if (result is DeleteResult.Failed) notify(R.string.msg_delete_failed)
    return result
}

/** Called after the system delete confirmation returns OK. */
fun MusicViewModel.onFilesDeleted() {
    selectedKeys.value = emptySet()
    notify(R.string.msg_deleted)
    library.triggerScan()
}

fun MusicViewModel.isFavorite(key: String): Boolean = userMap.value[key]?.favorite == true

fun MusicViewModel.setRingtone(song: SongEntity) {
    if (!FileActions.canWriteSystemSettings(app)) {
        notify(R.string.msg_write_settings_needed)
        runCatching {
            app.startActivity(FileActions.writeSettingsIntent(app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { notify(R.string.msg_action_failed) }
        return
    }
    scope.launch {
        val ok = withContext(AppDispatchers.IO) { FileActions.setAsRingtone(app, song) }
        notify(if (ok) R.string.msg_ringtone_set else R.string.msg_ringtone_failed)
    }
}

/** Writes text to cacheDir/exports and opens the system share sheet through the app FileProvider. */
fun MusicViewModel.shareTextFile(fileName: String, mime: String, text: String, title: String? = null) {
    scope.launch {
        val uri = withContext(AppDispatchers.IO) {
            runCatching {
                val dir = File(app.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, fileName)
                file.writeText(text)
                FileProvider.getUriForFile(app, "${app.packageName}.files", file)
            }.getOrNull()
        }
        if (uri == null) {
            notify(R.string.msg_share_unavailable)
            return@launch
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            if (title != null) putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            app.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }.onFailure { notify(R.string.msg_share_unavailable) }
    }
}
