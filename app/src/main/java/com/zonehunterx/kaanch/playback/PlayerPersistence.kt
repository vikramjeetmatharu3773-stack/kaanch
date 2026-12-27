package com.zonehunterx.kaanch.playback

import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Restores the queue snapshot the service prepared, so the queue sheet can show all rows. */
internal fun PlayerConnection.restoreLocalQueue() {
    val qs = queueStore ?: return
    scope.launch {
        val restore = runCatching { settingsStore.current().bool("play.restoreQueue") }.getOrDefault(true)
        if (!restore) return@launch
        if (_state.value.isPlaying || controller?.playWhenReady == true) return@launch
        val snap = withContext(AppDispatchers.io) { runCatching { qs.loadSnapshot() }.getOrNull() } ?: return@launch
        if (snap.keys.isEmpty()) return@launch
        val c = controller ?: return@launch
        val windowStart = if (snap.index >= PlayerConstants.WINDOW) snap.index else 0
        val window = snap.keys.drop(windowStart).take(PlayerConstants.WINDOW)
        val count = c.mediaItemCount
        val same = count > 0 && count == window.size &&
            (0 until count).all { c.getMediaItemAt(it).mediaId == window[it] }
        if (same || count == 0) {
            allKeys = window
            baseOrder = snap.keys
            windowBase = if (same) windowStart else 0
            loadedCursor = count
            _state.value = _state.value.copy(shuffleMode = if (snap.shuffle) "tracks" else "off")
            syncFromController()
        }
    }
}

/** Saves index/position/shuffle/repeat about once a second while connected. */
internal fun PlayerConnection.persistStateAsync() {
    val qs = queueStore ?: return
    val c = controller ?: return
    val index = windowBase + c.currentMediaItemIndex.coerceAtLeast(0)
    val position = c.currentPosition.coerceAtLeast(0L)
    val shuffle = _state.value.shuffleMode
    val repeat = c.repeatMode
    scope.launch {
        runCatching {
            val restore = withContext(AppDispatchers.io) { settingsStore.current().bool("play.restoreQueue") }
            if (restore) withContext(AppDispatchers.io) { qs.saveState(index, position, shuffle != "off", repeat) }
        }.onFailure { CrashLog.log("PlayerConnection", "Save state failed", it) }
    }
}

/** Saves the queue rows (for the full queue when it is stable) and the state. */
internal fun PlayerConnection.persistQueueAsync(
    ordered: List<String>,
    index: Int,
    shuffle: String,
    repeat: Int,
    positionMs: Long = 0L
) {
    val qs = queueStore ?: return
    scope.launch {
        runCatching {
            withContext(AppDispatchers.io) {
                val restore = settingsStore.current().bool("play.restoreQueue")
                if (!restore) return@withContext
                if (ordered.isNotEmpty() && (shuffle == "off" || windowBase == 0)) {
                    qs.saveQueue(ordered)
                    qs.saveState(index, positionMs, shuffle != "off", repeat)
                } else {
                    qs.saveState(index, positionMs, shuffle != "off", repeat)
                }
            }
        }.onFailure { CrashLog.log("PlayerConnection", "Save queue failed", it) }
    }
}
