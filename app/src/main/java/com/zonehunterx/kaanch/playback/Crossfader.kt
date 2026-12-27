package com.zonehunterx.kaanch.playback

import android.content.Context
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import com.zonehunterx.kaanch.core.CrashLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Dual-player crossfade. A second ExoPlayer starts the next item at volume 0 while the primary
 * fades out and pauses at its end; then the primary jumps to the next item and takes over.
 */
@UnstableApi
class Crossfader(
    private val context: Context,
    private val primary: ExoPlayer,
    private val renderersFactory: DefaultRenderersFactory,
    private val scope: CoroutineScope
) {
    private var secondary: ExoPlayer? = null
    private var job: Job? = null
    var isActive: Boolean = false
        private set

    fun maybeStart(crossfadeSec: Float, onAdvance: () -> Unit): Boolean {
        if (isActive || crossfadeSec <= 0f) return false
        val ms = (crossfadeSec * 1000f).toLong().coerceIn(500L, 12_000L)
        val duration = primary.duration
        val position = primary.currentPosition
        if (!primary.isPlaying || duration <= 0L || position < 0L) return false
        if (primary.repeatMode == Player.REPEAT_MODE_ONE) return false
        val remaining = duration - position
        if (remaining <= 0L || remaining > ms + 300L) return false
        val count = primary.mediaItemCount
        val index = primary.currentMediaItemIndex
        if (count <= 1 || index < 0) return false
        val nextIndex = if (index + 1 < count) index + 1 else if (primary.repeatMode == Player.REPEAT_MODE_ALL) 0 else return false
        if (nextIndex == index) return false
        val nextItem = primary.getMediaItemAt(nextIndex)
        if (nextItem.localConfiguration == null) return false
        return runCatching {
            val second = ExoPlayer.Builder(context, renderersFactory)
                .setAudioAttributes(androidx.media3.common.AudioAttributes.DEFAULT, false)
                .build()
            secondary = second
            second.setMediaItem(nextItem)
            second.volume = 0f
            second.prepare()
            second.play()
            primary.pauseAtEndOfMediaItems = true
            isActive = true
            val startVol = primary.volume.coerceIn(0f, 1f)
            job = scope.launch {
                try {
                    coroutineScope {
                        launch { Fader.ramp(startVol, 0f, ms) { primary.volume = it.coerceIn(0f, 1f) } }
                        launch { Fader.ramp(0f, 1f, ms) { second.volume = it.coerceIn(0f, 1f) } }
                    }
                    primary.volume = 1f
                    primary.pauseAtEndOfMediaItems = false
                    primary.seekTo(nextIndex, 0L)
                    primary.play()
                    second.stop()
                    onAdvance()
                } catch (t: Throwable) {
                    CrashLog.log("Crossfader", "Crossfade interrupted", t)
                } finally {
                    runCatching { second.release() }
                    if (secondary === second) secondary = null
                    isActive = false
                }
            }
            true
        }.onFailure { CrashLog.log("Crossfader", "Crossfade start failed", it) }.getOrDefault(false)
    }

    fun cancel() {
        job?.cancel()
        job = null
        runCatching { secondary?.release() }
        secondary = null
        if (isActive) {
            runCatching { primary.pauseAtEndOfMediaItems = false; primary.volume = 1f }
        }
        isActive = false
    }

    fun release() = cancel()
}
