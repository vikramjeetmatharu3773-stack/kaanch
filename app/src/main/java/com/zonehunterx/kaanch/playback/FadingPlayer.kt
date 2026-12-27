package com.zonehunterx.kaanch.playback

import androidx.media3.common.ForwardingPlayer
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** A Player wrapper that fades volume up on play and down before pausing. */
@UnstableApi
class FadingPlayer(
    private val inner: ExoPlayer,
    private val scope: CoroutineScope,
    private val fadeMs: () -> Long
) : ForwardingPlayer(inner) {
    private var fadeJob: Job? = null

    override fun play() {
        fadeJob?.cancel()
        super.play()
        val duration = fadeMs().coerceIn(0L, 2000L)
        if (duration == 0L) {
            inner.volume = 1f
            return
        }
        val from = inner.volume.coerceIn(0f, 1f)
        fadeJob = scope.launch {
            Fader.ramp(from, 1f, duration) { inner.volume = it.coerceIn(0f, 1f) }
            inner.volume = 1f
        }
    }

    override fun pause() {
        fadeJob?.cancel()
        val duration = fadeMs().coerceIn(0L, 2000L)
        if (duration == 0L || !inner.isPlaying) {
            pauseNow()
            return
        }
        val from = inner.volume.coerceIn(0f, 1f)
        fadeJob = scope.launch {
            Fader.ramp(from, 0f, duration) { inner.volume = it.coerceIn(0f, 1f) }
            pauseNow()
        }
    }

    private fun pauseNow() {
        super.pause()
        inner.volume = 1f
    }
}
