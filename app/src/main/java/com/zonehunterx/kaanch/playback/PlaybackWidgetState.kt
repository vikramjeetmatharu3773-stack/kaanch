package com.zonehunterx.kaanch.playback

import android.content.Context
import com.zonehunterx.kaanch.widget.WidgetState
import com.zonehunterx.kaanch.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Last widget state published by this process, so ticks only write on real changes. */
internal object WidgetSync {
    var initialized: Boolean = false
    var lastKey: String? = null
    var lastPlaying: Boolean = false
}

/** Publishes the current track/play state to home-screen widgets and refreshes them when it changes. */
internal fun PlaybackService.syncWidgetState() {
    val key = exo.currentMediaItem?.mediaId
    val playing = exo.isPlaying
    if (WidgetSync.initialized && WidgetSync.lastKey == key && WidgetSync.lastPlaying == playing) return
    WidgetSync.initialized = true
    WidgetSync.lastKey = key
    WidgetSync.lastPlaying = playing
    val appContext = applicationContext
    serviceScope.launch {
        runCatching { WidgetState.write(appContext, key, playing) }
        runCatching { WidgetUpdater.refreshAll(appContext) }
    }
}

/** Marks widgets as stopped when the service goes away while it was still flagged as playing. */
internal fun PlaybackService.publishWidgetStopped(scope: CoroutineScope) {
    val key = WidgetSync.lastKey
    if (!WidgetSync.initialized || !WidgetSync.lastPlaying) return
    WidgetSync.lastPlaying = false
    val appContext: Context = applicationContext
    scope.launch {
        runCatching { WidgetState.write(appContext, key, false) }
        runCatching { WidgetUpdater.refreshAll(appContext) }
    }
}
