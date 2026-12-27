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

fun MusicViewModel.createPlaylist(name: String, keys: List<String> = emptyList(), then: (Long) -> Unit = {}) {
    scope.launch {
        val id = runCatching {
            withContext(AppDispatchers.io) {
                val newId = playlistsRepo.createPlaylist(name)
                if (keys.isNotEmpty()) playlistsRepo.addSongs(newId, keys)
                newId
            }
        }.getOrNull()
        if (id != null) {
            notify(R.string.msg_playlist_created)
            then(id)
        } else notify(R.string.msg_action_failed)
    }
}

fun MusicViewModel.createSmartPlaylist(name: String, rules: SmartRules = SmartRules(), then: (Long) -> Unit = {}) {
    scope.launch {
        val id = runCatching { withContext(AppDispatchers.io) { playlistsRepo.createSmartPlaylist(name, rules) } }.getOrNull()
        if (id != null) {
            notify(R.string.msg_playlist_created)
            then(id)
        } else notify(R.string.msg_action_failed)
    }
}

fun MusicViewModel.addToPlaylist(playlistId: Long, keys: List<String>) {
    if (keys.isEmpty()) return
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { playlistsRepo.addSongs(playlistId, keys) } }
            .onSuccess { notify(R.string.msg_added_to_playlist) }
            .onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.addSelectionToPlaylist(playlistId: Long) {
    addToPlaylist(playlistId, selectedKeys.value.toList())
}

fun MusicViewModel.addKeysToTag(tagId: Long, keys: List<String>) {
    if (keys.isEmpty()) return
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { library.addTagToSongs(tagId, keys) } }
            .onSuccess { notify(R.string.msg_tag_added) }
            .onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.addKeysToFavorites(keys: List<String>) {
    if (keys.isEmpty()) return
    scope.launch {
        runCatching {
            withContext(AppDispatchers.IO) { keys.forEach { library.setFavorite(it, true) } }
        }.onSuccess { notify(R.string.msg_added_favorite) }.onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.createTag(name: String, keys: List<String>) {
    if (name.isBlank() || keys.isEmpty()) return
    scope.launch {
        runCatching {
            withContext(AppDispatchers.IO) {
                val id = library.createTag(name.trim())
                library.addTagToSongs(id, keys)
            }
        }.onSuccess { notify(R.string.msg_tag_added) }.onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.removeSongFromTag(songKey: String, tagId: Long) {
    scope.launch { runCatching { withContext(AppDispatchers.IO) { library.removeTagFromSong(songKey, tagId) } } }
}

fun MusicViewModel.deleteTag(tagId: Long) {
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { library.deleteTag(tagId) } }
            .onSuccess { notify(R.string.msg_tag_deleted) }
    }
}

fun MusicViewModel.importM3u(uri: Uri) {
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { playlistsRepo.importM3u(uri) } }
            .onSuccess { result ->
                if (result != null) {
                    notify(R.string.msg_playlist_imported)
                    navigate("playlist/${result.playlistId}")
                } else notify(R.string.msg_action_failed)
            }
            .onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.removeFromPlaylist(playlistId: Long, songKey: String) {
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { playlistsRepo.removeSong(playlistId, songKey) } }
            .onSuccess { notify(R.string.msg_removed_from_playlist) }
            .onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.reorderPlaylist(playlistId: Long, newOrder: List<String>) {
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { playlistsRepo.replaceItems(playlistId, newOrder) } }
            .onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.exportM3u(playlistId: Long, name: String) {
    scope.launch {
        val text = runCatching { withContext(AppDispatchers.IO) { playlistsRepo.exportM3u(playlistId) } }.getOrNull()
        if (text.isNullOrBlank()) notify(R.string.msg_action_failed)
        else {
            val safe = name.ifBlank { "playlist" }.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').ifBlank { "playlist" }
            shareTextFile("$safe.m3u", "audio/x-mpegurl", text, name)
        }
    }
}

fun MusicViewModel.renamePlaylist(id: Long, name: String) {
    if (name.isBlank()) return
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { playlistsRepo.renamePlaylist(id, name.trim()) } }
            .onSuccess { notify(R.string.msg_playlist_renamed) }
            .onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.duplicatePlaylist(id: Long, then: (Long) -> Unit = {}) {
    scope.launch {
        val newId = runCatching { withContext(AppDispatchers.IO) { playlistsRepo.duplicatePlaylist(id) } }.getOrNull()
        if (newId != null) { notify(R.string.msg_playlist_duplicated); then(newId) } else notify(R.string.msg_action_failed)
    }
}

fun MusicViewModel.deletePlaylist(id: Long, then: () -> Unit = {}) {
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { playlistsRepo.deletePlaylist(id) } }
            .onSuccess { notify(R.string.msg_playlist_deleted); then() }
            .onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.setPlaylistCover(id: Long, uri: String?) {
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { playlistsRepo.setCover(id, uri) } }
            .onFailure { notify(R.string.msg_action_failed) }
    }
}

fun MusicViewModel.updateSmartRules(id: Long, rules: SmartRules) {
    scope.launch {
        runCatching { withContext(AppDispatchers.IO) { playlistsRepo.updateSmartRules(id, rules) } }
            .onSuccess { notify(R.string.msg_saved) }
            .onFailure { notify(R.string.msg_action_failed) }
    }
}
