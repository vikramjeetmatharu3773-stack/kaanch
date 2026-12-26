package com.zonehunterx.kaanch.ui

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.zonehunterx.kaanch.data.Song
import com.zonehunterx.kaanch.data.SongRepository
import com.zonehunterx.kaanch.playback.PlaybackService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val QUEUE_BEFORE = 100
private const val QUEUE_SIZE = 500

data class UiState(
    val songs: List<Song> = emptyList(),
    val loading: Boolean = false,
    val title: String? = null,
    val artist: String? = null,
    val isPlaying: Boolean = false
)

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    private var controller: MediaController? = null
    private val controllerFuture = MediaController.Builder(
        app, SessionToken(app, ComponentName(app, PlaybackService::class.java))
    ).buildAsync()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync(player)
    }

    init {
        controllerFuture.addListener({
            runCatching { controllerFuture.get() }.onSuccess {
                controller = it
                it.addListener(listener)
                sync(it)
            }
        }, ContextCompat.getMainExecutor(app))
    }

    private fun sync(player: Player) {
        _state.update {
            it.copy(
                title = player.currentMediaItem?.mediaMetadata?.title?.toString(),
                artist = player.currentMediaItem?.mediaMetadata?.artist?.toString(),
                isPlaying = player.isPlaying
            )
        }
    }

    fun scan() {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            val songs = SongRepository.scan(getApplication())
            _state.update { it.copy(songs = songs, loading = false) }
        }
    }

    fun play(index: Int) {
        val player = controller ?: return
        val songs = _state.value.songs
        if (index !in songs.indices) return
        val from = (index - QUEUE_BEFORE).coerceAtLeast(0)
        val to = (from + QUEUE_SIZE).coerceAtMost(songs.size)
        player.setMediaItems(songs.subList(from, to).map { it.toMediaItem() }, index - from, 0L)
        player.prepare()
        player.play()
    }

    fun toggle() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            player.prepare()
            player.play()
        }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    private fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(title).setArtist(artist).setAlbumTitle(album).build()
        )
        .build()

    override fun onCleared() {
        controller?.removeListener(listener)
        MediaController.releaseFuture(controllerFuture)
    }
}
