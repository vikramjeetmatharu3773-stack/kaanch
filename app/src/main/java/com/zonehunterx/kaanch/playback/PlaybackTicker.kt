package com.zonehunterx.kaanch.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.media.TagReader
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Player events and the 200 ms ticker: stats, resume, A-B repeat, sleep expiry and crossfade. */
internal fun PlaybackService.createPlayerListener(): Player.Listener = object : Player.Listener {
    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) sleepTimer.onTrackChanged()
        refreshGainForCurrent()
        onTrackStarted(mediaItem, reason)
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_READY) {
            failureStreak = 0
            errorText = null
        }
        if (playbackState == Player.STATE_ENDED) {
            sleepTimer.expireNow()
            finishStats(completed = true)
            clearResume(force = true)
        }
    }

    override fun onPlayerError(error: PlaybackException) = handlePlayerError(error)

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK) statsLastPosMs = newPosition.positionMs
        refreshGainForCurrent()
    }
}

internal fun PlaybackService.startTicker() {
    serviceScope.launch {
        while (isActive) {
            delay(200L)
            runCatching { tick() }.onFailure { CrashLog.log("PlaybackService", "tick", it) }
        }
    }
}

internal fun PlaybackService.refreshGainForCurrent() {
    val key = exo.currentMediaItem?.mediaId ?: return
    serviceScope.launch {
        val gain = computeGain(key)
        if (exo.currentMediaItem?.mediaId == key) channelProcessor.gain = gain
    }
}

private suspend fun PlaybackService.computeGain(key: String): Float {
    val mode = settings.str("audio.replayGain")
    if (mode == ReplayGain.MODE_OFF) return 1f
    val song = withContext(AppDispatchers.io) {
        runCatching { libraryRepository.songDao.findByKey(key) }.getOrNull()
    } ?: return 1f
    val uri = Uri.parse(song.uri)
    val (trackDb, albumDb) = withContext(AppDispatchers.io) { TagReader.readReplayGain(this@computeGain, uri) }
    val (trackPeak, albumPeak) = withContext(AppDispatchers.io) { TagReader.readPeaks(this@computeGain, uri) }
    val track = trackDb ?: song.replayTrackDb
    val album = albumDb ?: song.replayAlbumDb
    return ReplayGain.computeGain(mode, track, album, settings.float("audio.preampDb"), trackPeak, albumPeak)
}

private fun PlaybackService.onTrackStarted(mediaItem: MediaItem?, reason: Int) {
    statsKey = mediaItem?.mediaId
    statsAccumMs = 0L
    statsLastPosMs = exo.currentPosition.coerceAtLeast(0L)
    statsRecorded = false
    lastResumeSaveMs = 0L
    if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) return
    val key = mediaItem?.mediaId ?: return
    if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
        serviceScope.launch { maybeRestoreResume(key) }
    }
}

private suspend fun PlaybackService.maybeRestoreResume(key: String) {
    delay(250L)
    val duration = exo.duration.takeIf { it > 0L } ?: return
    if (duration < resumeThresholdMs()) return
    val resume = withContext(AppDispatchers.io) {
        runCatching { libraryRepository.songDao.getUser(key)?.resumeMs ?: 0L }.getOrDefault(0L)
    }
    if (resume in 3000L until (duration - 3000L) && exo.currentMediaItem?.mediaId == key) {
        exo.seekTo(resume)
        statsLastPosMs = resume
        lastResumeSaveMs = resume
    }
}

private fun PlaybackService.resumeThresholdMs(): Long = settings.float("play.longFileResumeMin").toLong() * 60_000L

private fun PlaybackService.tick() {
    val playing = exo.isPlaying
    val pos = exo.currentPosition.coerceAtLeast(0L)
    val dur = exo.duration.takeIf { it > 0L } ?: 0L
    if (playing) {
        val delta = pos - statsLastPosMs
        if (delta in 1..2000L) statsAccumMs += delta
    }
    statsLastPosMs = pos

    if (playing && !statsRecorded && dur > 0L && settings.bool("stats.enabled")) {
        val key = statsKey
        val threshold = (dur * settings.float("stats.countAfterPercent").coerceIn(0f, 100f) / 100f).toLong()
        if (key != null && statsAccumMs >= threshold) {
            statsRecorded = true
            val played = statsAccumMs
            serviceScope.launch {
                runCatching { withContext(AppDispatchers.io) { container.statsRepository.recordPlay(key, played, false) } }
            }
        }
    }

    if (playing && abState.enabled) {
        AbRepeatLogic.jumpTarget(pos, abState)?.let { target ->
            exo.seekTo(target)
            statsLastPosMs = target
        }
    }

    if (playing && dur > 0L && dur >= resumeThresholdMs() && pos in 1L until (dur - 2000L) && pos - lastResumeSaveMs >= 5000L) {
        lastResumeSaveMs = pos
        val key = statsKey
        if (key != null) {
            serviceScope.launch {
                runCatching {
                    withContext(AppDispatchers.io) {
                        libraryRepository.songDao.ensureUser(key)
                        libraryRepository.songDao.setResume(key, pos)
                    }
                }
            }
        }
    }

    if (playing && dur > 0L && pos >= dur - 1500L) clearResume(force = false)

    if (sleepTimer.state.value.mode == SleepMode.END_OF_QUEUE && exo.playbackState == Player.STATE_ENDED) {
        sleepTimer.expireNow()
    }

    val cf = settings.float("play.crossfadeSec")
    if (cf > 0f && playing) crossfader.maybeStart(cf) { refreshGainForCurrent() }
    syncWidgetState()
}

private fun PlaybackService.clearResume(force: Boolean) {
    if (!force && exo.currentPosition < 3000L) return
    lastResumeSaveMs = 0L
    val key = statsKey ?: return
    serviceScope.launch {
        runCatching { withContext(AppDispatchers.io) { libraryRepository.songDao.setResume(key, 0L) } }
    }
}

private fun PlaybackService.finishStats(completed: Boolean) {
    val key = statsKey ?: return
    val dur = exo.duration.takeIf { it > 0L } ?: 0L
    val threshold = if (dur > 0L) (dur * settings.float("stats.countAfterPercent").coerceIn(0f, 100f) / 100f).toLong() else 0L
    if (settings.bool("stats.enabled") && !statsRecorded && statsAccumMs > 0L && statsAccumMs >= threshold) {
        val played = statsAccumMs
        statsRecorded = true
        serviceScope.launch {
            runCatching { withContext(AppDispatchers.io) { container.statsRepository.recordPlay(key, played, completed) } }
        }
    }
    statsAccumMs = 0L
}

private fun PlaybackService.handlePlayerError(error: PlaybackException) {
    CrashLog.log("PlaybackService", "Playback error ${error.errorCodeName}", error)
    failureStreak++
    val key = exo.currentMediaItem?.mediaId
    val missing = error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION
    errorText = if (missing) "missing_file" else "bad_file"
    if (missing && !key.isNullOrEmpty()) {
        serviceScope.launch {
            runCatching {
                withContext(AppDispatchers.io) {
                    libraryRepository.songDao.findByKey(key)?.let { libraryRepository.markGone(it) }
                }
            }
        }
    }
    val count = exo.mediaItemCount
    val index = exo.currentMediaItemIndex
    val hasNext = index + 1 < count || (exo.repeatMode == Player.REPEAT_MODE_ALL && count > 1)
    if (failureStreak >= 5 || count <= 1 || !hasNext) {
        exo.pause()
        return
    }
    if (index + 1 < count) exo.seekToNextMediaItem() else exo.seekTo(0, 0L)
    exo.prepare()
    exo.play()
}
