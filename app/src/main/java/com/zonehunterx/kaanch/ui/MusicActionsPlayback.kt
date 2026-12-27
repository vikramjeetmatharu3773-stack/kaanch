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

/** Playback, library, playlist and file actions shared by all screens. */
fun MusicViewModel.playSong(song: SongEntity, queue: List<SongEntity> = listOf(song)) {
    val list = queue.ifEmpty { listOf(song) }
    val index = list.indexOfFirst { it.key == song.key }.let { if (it < 0) 0 else it }
    playerConnection.playInOrder(list.map { it.key }, index)
}

fun MusicViewModel.playShuffled(songs: List<SongEntity>) {
    if (songs.isEmpty()) return
    playerConnection.playShuffled(songs.map { it.key }, 0, "tracks")
}

fun MusicViewModel.playShuffled(songs: List<SongEntity>, mode: String) {
    if (songs.isEmpty()) return
    playerConnection.playShuffled(songs.map { it.key }, 0, mode)
}

fun MusicViewModel.onSongTap(song: SongEntity, queue: List<SongEntity>) {
    if (selectedKeys.value.isNotEmpty()) {
        toggleSelect(song.key)
        return
    }
    playSong(song, queue)
}

fun MusicViewModel.onSongLongPress(song: SongEntity) {
    toggleSelect(song.key)
}

fun MusicViewModel.onRowSwipe(kind: RowSwipeKind, song: SongEntity) {
    when (kind) {
        RowSwipeKind.PLAY_NEXT -> {
            playerConnection.playNext(listOf(song.key))
            notify(R.string.msg_added_play_next)
        }
        RowSwipeKind.ENQUEUE -> {
            playerConnection.addToQueue(listOf(song.key))
            notify(R.string.msg_added_to_queue)
        }
        RowSwipeKind.FAVORITE -> toggleFavorite(song.key)
    }
}

fun MusicViewModel.toggleFavorite(key: String) {
    scope.launch {
        val nowFavorite = runCatching { withContext(AppDispatchers.io) { library.toggleFavorite(key) } }.getOrDefault(false)
        notify(if (nowFavorite) R.string.msg_added_favorite else R.string.msg_removed_favorite)
    }
}

fun MusicViewModel.setRating(key: String, rating: Int) {
    scope.launch { runCatching { withContext(AppDispatchers.io) { library.setRating(key, rating.coerceIn(0, 5)) } } }
}

fun MusicViewModel.setLyricsOffset(key: String, offsetMs: Long) {
    scope.launch { runCatching { withContext(AppDispatchers.IO) { library.setLyricsOffset(key, offsetMs) } } }
}

fun MusicViewModel.addToQueue(songs: List<SongEntity>) {
    if (songs.isEmpty()) return
    playerConnection.addToQueue(songs.map { it.key })
    notify(R.string.msg_added_to_queue)
}

fun MusicViewModel.addToQueue(keys: List<String>) {
    if (keys.isEmpty()) return
    playerConnection.addToQueue(keys)
    notify(R.string.msg_added_to_queue)
}

fun MusicViewModel.playNext(songs: List<SongEntity>) {
    if (songs.isEmpty()) return
    playerConnection.playNext(songs.map { it.key })
    notify(R.string.msg_added_play_next)
}

fun MusicViewModel.playNext(keys: List<String>) {
    if (keys.isEmpty()) return
    playerConnection.playNext(keys)
    notify(R.string.msg_added_play_next)
}

fun MusicViewModel.saveQueueAsPlaylist(name: String) {
    val keys = player.value.queueKeys.ifEmpty { playerConnection.allKeys }
    if (keys.isEmpty()) return
    scope.launch {
        runCatching {
            withContext(AppDispatchers.io) {
                val id = playlistsRepo.createPlaylist(name)
                playlistsRepo.addSongs(id, keys)
            }
        }.onSuccess { notify(R.string.msg_playlist_saved) }.onFailure { notify(R.string.msg_action_failed) }
    }
}

