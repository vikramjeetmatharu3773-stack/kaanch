package com.zonehunterx.kaanch.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.prefs.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The UI's only route to playback. Holds a MediaController and sends a bounded window of
 * media IDs (at most 500) to PlaybackService, topping it up before the window ends.
 * Also persists the full queue and playback position locally for restore after process death.
 */
class PlayerConnection(
    internal val context: Context,
    internal val scope: CoroutineScope,
    internal val settingsStore: SettingsStore,
    internal val albumOf: (String) -> String = { "" },
    internal val queueStore: QueueStore? = null
) {
    internal val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    internal var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null
    private var ticker: Job? = null
    internal var allKeys: List<String> = emptyList()
    internal var baseOrder: List<String> = emptyList()
    internal var loadedCursor: Int = 0
    internal var windowBase: Int = 0
    private var pollTick = 0
    private var pendingPlay: PendingPlay? = null
    private var sleepTimerJob: Job? = null
    private var abState = AbRepeatState()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromController()
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.value = _state.value.copy(errorMessage = error.errorCodeName)
        }
    }

    fun connect() {
        if (controller != null || future != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val f = MediaController.Builder(context, token).buildAsync()
        future = f
        f.addListener({
            try {
                controller = f.get()
                controller?.addListener(playerListener)
                syncFromController()
                startTicker()
                restoreLocalQueue()
                val pending = pendingPlay
                if (pending != null) {
                    pendingPlay = null
                    playQueue(pending.keys, pending.startIndex, pending.positionMs)
                }
            } catch (t: Throwable) {
                pendingPlay = null
                CrashLog.log("PlayerConnection", "Connect failed", t)
                _state.value = _state.value.copy(connected = false, message = "player_unavailable")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun disconnect() {
        ticker?.cancel()
        ticker = null
        persistStateAsync()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        future?.let { MediaController.releaseFuture(it) }
        future = null
        _state.value = PlayerUiState()
    }


    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (controller != null) {
                syncFromController()
                if (abState.enabled) {
                    AbRepeatLogic.jumpTarget(_state.value.positionMs, abState)?.let { target ->
                        controller?.seekTo(target)
                    }
                }
                pollTick++
                if (pollTick % 4 == 0) this@PlayerConnection.pollServiceState()
                if (pollTick % 4 == 0) persistStateAsync()
                delay(250L)
            }
        }
    }



    internal fun syncFromController() {
        val c = controller ?: return
        val count = c.mediaItemCount
        val keys = ArrayList<String>(count)
        for (i in 0 until count) keys += c.getMediaItemAt(i).mediaId
        val index = c.currentMediaItemIndex.coerceAtLeast(0)
        val duration = c.duration.takeIf { it > 0L } ?: 0L
        val position = c.currentPosition.coerceIn(0L, if (duration > 0L) duration else Long.MAX_VALUE)
        val buffered = c.bufferedPosition.coerceAtLeast(position)
        val currentKey = c.currentMediaItem?.mediaId
        _state.value = _state.value.copy(
            connected = true,
            isPlaying = c.isPlaying,
            playbackState = c.playbackState,
            currentKey = currentKey,
            durationMs = duration,
            positionMs = position,
            bufferedMs = buffered,
            queueKeys = keys,
            currentIndex = index,
            repeatMode = c.repeatMode
        )
        maybeTopUp(c, count, index)
    }

    private fun maybeTopUp(c: MediaController, count: Int, index: Int) {
        if (allKeys.isEmpty() || loadedCursor >= allKeys.size) return
        if (count == 0 || index >= count - 100) {
            val chunk = allKeys.drop(loadedCursor).take(WINDOW)
            if (chunk.isNotEmpty()) {
                loadedCursor += chunk.size
                c.addMediaItems(chunk.map { unresolved(it) })
            }
        }
    }

    internal fun unresolved(key: String): MediaItem =
        MediaItem.Builder()
            .setMediaId(key)
            .setUri("music://track/${Uri.encode(key)}")
            .build()

    internal fun ensureConnected(): MediaController? {
        if (controller == null) connect()
        return controller
    }

    fun playQueue(keys: List<String>, startIndex: Int = 0, positionMs: Long = 0L) {
        if (keys.isEmpty()) return
        val c = controller
        if (c == null) {
            // Cold start: remember the request and play as soon as the controller connects.
            pendingPlay = PendingPlay(keys, startIndex, positionMs)
            connect()
            return
        }
        val safeStart = startIndex.coerceIn(keys.indices)
        baseOrder = keys
        val mode = _state.value.shuffleMode
        val startKey = keys[safeStart]
        val ordered: List<String>
        val effectiveStart: Int
        if (mode == "off") {
            ordered = keys
            effectiveStart = safeStart
        } else {
            val rest = keys.filterIndexed { i, _ -> i != safeStart }
            ordered = listOf(startKey) + shuffleKeys(rest, mode, albumOf)
            effectiveStart = 0
        }
        val windowStart = if (effectiveStart >= WINDOW) effectiveStart else 0
        allKeys = ordered.drop(windowStart)
        windowBase = windowStart
        loadedCursor = 0
        val chunk = allKeys.take(WINDOW)
        loadedCursor = chunk.size
        val indexInChunk = effectiveStart - windowStart
        c.setMediaItems(chunk.map { unresolved(it) }, indexInChunk.coerceIn(chunk.indices), positionMs.coerceAtLeast(0L))
        c.prepare()
        c.play()
        persistQueueAsync(ordered, effectiveStart, mode, c.repeatMode, positionMs.coerceAtLeast(0L))
    }

    fun playSong(key: String) = playQueue(listOf(key), 0)
    fun playSongInQueue(keys: List<String>, index: Int, positionMs: Long = 0L) = playQueue(keys, index, positionMs)

    fun playPause() {
        val c = controller ?: return
        if (c.isPlaying || c.playWhenReady) c.pause() else { c.prepare(); c.play() }
    }

    fun play() { ensureConnected()?.play() }
    fun pause() { controller?.pause() }
    fun stop() { controller?.stop() }

    fun seekTo(positionMs: Long) {
        val c = controller ?: return
        val dur = c.duration
        val target = positionMs.coerceAtLeast(0L).let { if (dur > 0L) it.coerceAtMost(dur) else it }
        c.seekTo(target)
    }

    fun seekToItem(index: Int, positionMs: Long = 0L) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        c.seekTo(index, positionMs.coerceAtLeast(0L))
        c.prepare()
        c.play()
    }

    fun skipNext() { controller?.seekToNextMediaItem() }

    fun skipPrevious() {
        val c = controller ?: return
        if (_state.value.positionMs > 3000L) c.seekTo(0L) else c.seekToPreviousMediaItem()
    }

    // ---- Sleep timer ----

    fun startSleepTimer(minutes: Int, fadeMs: Long) {
        cancelSleepTimer()
        val c = controller ?: return
        sleepTimerJob = scope.launch {
            var remaining = minutes * 60_000L
            while (remaining > 0L && controller != null) {
                delay(1000L)
                remaining -= 1000L
            }
            if (controller != null) {
                c.pause()
            }
            sleepTimerJob = null
        }
    }

    fun setSleepEndOfSong() {
        cancelSleepTimer()
        // End-of-song is handled by the service ticker via onTrackChanged.
    }

    fun setSleepEndOfQueue() {
        cancelSleepTimer()
        // End-of-queue is handled by the service ticker via STATE_ENDED.
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
    }

    // ---- A-B repeat ----

    fun setAbRepeat(aMs: Long?, bMs: Long?, enabled: Boolean) {
        abState = AbRepeatState(aMs = aMs, bMs = bMs, enabled = enabled)
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncFromController()
        persistStateAsync()
    }

    fun setRepeatMode(mode: Int) {
        controller?.repeatMode = mode.coerceIn(0, 2)
        syncFromController()
        persistStateAsync()
    }

    fun jumpToQueueKey(key: String) {
        val index = _state.value.queueKeys.indexOf(key)
        if (index >= 0) seekToItem(index)
    }

    fun consumeMessage() {
        if (_state.value.message != null) _state.value = _state.value.copy(message = null)
    }

    fun clearError() {
        if (_state.value.errorMessage != null) _state.value = _state.value.copy(errorMessage = null)
    }

    fun setSpeedPitch(speed: Float, pitch: Float) {
        val c = controller ?: return
        val s = speed.coerceIn(0.25f, 3f)
        val p = pitch.coerceIn(0.5f, 2f)
        c.playbackParameters = PlaybackParameters(s, p)
        _state.value = _state.value.copy(speed = s, pitch = p)
    }

    companion object {
        const val WINDOW = PlayerConstants.WINDOW
    }
}

private data class PendingPlay(val keys: List<String>, val startIndex: Int, val positionMs: Long)
