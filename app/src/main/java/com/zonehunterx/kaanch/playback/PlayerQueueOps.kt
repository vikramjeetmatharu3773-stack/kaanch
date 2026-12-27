package com.zonehunterx.kaanch.playback

import androidx.media3.session.MediaController

internal fun shuffleKeys(keys: List<String>, mode: String, albumOf: (String) -> String): List<String> = when (mode) {
    "tracks" -> ShuffleOrder.tracks(keys)
    "albums" -> ShuffleOrder.albums(keys, albumOf)
    else -> keys
}

/** Cycles shuffle: off -> true track shuffle -> album shuffle -> off. Keeps the current song playing. */
fun PlayerConnection.cycleShuffle() {
    val next = when (_state.value.shuffleMode) {
        "off" -> "tracks"
        "tracks" -> "albums"
        else -> "off"
    }
    rebuildWithShuffleMode(next)
}

fun PlayerConnection.toggleShuffle() =
    rebuildWithShuffleMode(if (_state.value.shuffleMode == "off") "tracks" else "off")

fun PlayerConnection.setShuffleMode(mode: String) = rebuildWithShuffleMode(mode)

private fun PlayerConnection.rebuildWithShuffleMode(mode: String) {
    val c = controller ?: return
    val currentKey = c.currentMediaItem?.mediaId ?: _state.value.currentKey
    val position = c.currentPosition.coerceAtLeast(0L)
    val wasPlaying = c.isPlaying || c.playWhenReady
    if (baseOrder.isEmpty()) baseOrder = _state.value.queueKeys
    val source = if (baseOrder.isEmpty()) _state.value.queueKeys else baseOrder
    if (source.isEmpty()) return
    val ordered: List<String> = if (mode == "off") {
        if (currentKey != null) listOf(currentKey) + baseOrder.filter { it != currentKey } else baseOrder
    } else if (currentKey != null) {
        listOf(currentKey) + shuffleKeys(source.filter { it != currentKey }, mode, albumOf)
    } else {
        shuffleKeys(source, mode, albumOf)
    }
    allKeys = ordered
    windowBase = 0
    val chunk = allKeys.take(PlayerConstants.WINDOW)
    loadedCursor = chunk.size
    _state.value = _state.value.copy(shuffleMode = mode)
    c.setMediaItems(chunk.map { unresolved(it) }, 0, position)
    c.prepare()
    if (wasPlaying) c.play()
    syncFromController()
    persistQueueAsync(ordered, 0, mode, c.repeatMode, position)
}

/** Full queue rows in playback order, for persistence. */
internal fun PlayerConnection.rowsForPersistence(): List<String> =
    if (_state.value.shuffleMode == "off" && baseOrder.isNotEmpty()) baseOrder else allKeys

internal fun PlayerConnection.currentFullIndex(): Int =
    windowBase + (controller?.currentMediaItemIndex ?: 0).coerceAtLeast(0)

fun PlayerConnection.playNext(keys: List<String>) {
    if (keys.isEmpty()) return
    val c = controller ?: return
    val index = (c.currentMediaItemIndex + 1).coerceIn(0, c.mediaItemCount)
    val safeIndex = index.coerceAtMost(allKeys.size)
    allKeys = allKeys.toMutableList().apply { addAll(safeIndex, keys) }
    loadedCursor = (loadedCursor + keys.size).coerceAtMost(allKeys.size)
    c.addMediaItems(index, keys.map { unresolved(it) })
    persistQueueAsync(rowsForPersistence(), currentFullIndex(), _state.value.shuffleMode, c.repeatMode, c.currentPosition)
}

fun PlayerConnection.addToQueue(keys: List<String>) {
    if (keys.isEmpty()) return
    val c = controller ?: return
    allKeys = allKeys + keys
    if (loadedCursor >= allKeys.size - keys.size) {
        loadedCursor += keys.size
        c.addMediaItems(keys.map { unresolved(it) })
    }
    persistQueueAsync(rowsForPersistence(), currentFullIndex(), _state.value.shuffleMode, c.repeatMode, c.currentPosition)
}

fun PlayerConnection.removeQueueItem(index: Int) {
    val c: MediaController = controller ?: return
    if (index !in 0 until c.mediaItemCount) return
    c.removeMediaItem(index)
    if (index < allKeys.size) {
        allKeys = allKeys.toMutableList().apply { removeAt(index) }
        if (index < loadedCursor) loadedCursor = (loadedCursor - 1).coerceAtLeast(0)
    }
    syncFromController()
    persistQueueAsync(rowsForPersistence(), currentFullIndex(), _state.value.shuffleMode, c.repeatMode, c.currentPosition)
}

fun PlayerConnection.moveQueueItem(fromIndex: Int, toIndex: Int) {
    val c = controller ?: return
    if (fromIndex !in 0 until c.mediaItemCount || toIndex !in 0 until c.mediaItemCount) return
    if (fromIndex == toIndex) return
    val key = c.getMediaItemAt(fromIndex).mediaId
    c.moveMediaItem(fromIndex, toIndex)
    if (fromIndex < allKeys.size) {
        val mutable = allKeys.toMutableList()
        mutable.removeAt(fromIndex)
        mutable.add(toIndex.coerceIn(0, mutable.size), key)
        allKeys = mutable
    }
    if (_state.value.shuffleMode == "off" && baseOrder.isNotEmpty()) {
        val mutable = baseOrder.toMutableList()
        val realFrom = windowBase + fromIndex
        val realTo = windowBase + toIndex
        if (realFrom in mutable.indices && realTo in mutable.indices) {
            val moved = mutable.removeAt(realFrom)
            mutable.add(realTo, moved)
            baseOrder = mutable
        }
    }
    syncFromController()
    persistQueueAsync(rowsForPersistence(), currentFullIndex(), _state.value.shuffleMode, c.repeatMode, c.currentPosition)
}

fun PlayerConnection.clearQueue() {
    val c = controller ?: return
    c.clearMediaItems()
    c.stop()
    allKeys = emptyList()
    baseOrder = emptyList()
    loadedCursor = 0
    windowBase = 0
    persistQueueAsync(emptyList(), 0, _state.value.shuffleMode, c.repeatMode, 0L)
    syncFromController()
}

/** Starts a queue in order (shuffle off), even after a cold connect. */
fun PlayerConnection.playInOrder(keys: List<String>, startIndex: Int = 0, mode: String = "off") {
    if (keys.isEmpty()) return
    _state.value = _state.value.copy(shuffleMode = mode)
    playQueue(keys, startIndex)
}

/** Starts a queue with track or album shuffle (the start song plays first, the rest is shuffled). */
fun PlayerConnection.playShuffled(keys: List<String>, startIndex: Int = 0, mode: String = "tracks") {
    if (keys.isEmpty()) return
    _state.value = _state.value.copy(shuffleMode = mode)
    playQueue(keys, startIndex)
}

/** Re-inserts a song at a queue position (used by Undo after removing a queue item). */
fun PlayerConnection.restoreQueueItem(index: Int, key: String) {
    val c = controller ?: return
    val safe = index.coerceIn(0, c.mediaItemCount)
    c.addMediaItems(safe, listOf(unresolved(key)))
    val pos = safe.coerceIn(0, allKeys.size)
    allKeys = allKeys.toMutableList().apply { add(pos, key) }
    loadedCursor = (loadedCursor + 1).coerceAtMost(allKeys.size)
    syncFromController()
    persistQueueAsync(rowsForPersistence(), currentFullIndex(), _state.value.shuffleMode, c.repeatMode, c.currentPosition)
}
