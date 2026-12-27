package com.zonehunterx.kaanch.playback

import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.session.SessionCommand
import com.zonehunterx.kaanch.core.CrashLog
import java.util.concurrent.TimeUnit

private fun PlayerConnection.sendMusicCommand(action: String, args: Bundle) {
    val c = controller ?: return
    c.sendCustomCommand(SessionCommand(action, Bundle()), args)
}

fun PlayerConnection.startSleepTimer(minutes: Int, fadeMs: Long) {
    sendMusicCommand(PlaybackCommands.SLEEP, Bundle().apply {
        putInt(PlaybackCommands.ARG_MINUTES, minutes)
        putString(PlaybackCommands.ARG_MODE, "minutes")
        putLong(PlaybackCommands.ARG_FADE, fadeMs)
    })
}

fun PlayerConnection.setSleepEndOfSong() = sendMusicCommand(PlaybackCommands.SLEEP, Bundle().apply {
    putString(PlaybackCommands.ARG_MODE, "end_song")
    putLong(PlaybackCommands.ARG_FADE, 0L)
})

fun PlayerConnection.setSleepEndOfQueue() = sendMusicCommand(PlaybackCommands.SLEEP, Bundle().apply {
    putString(PlaybackCommands.ARG_MODE, "end_queue")
    putLong(PlaybackCommands.ARG_FADE, 0L)
})

fun PlayerConnection.cancelSleepTimer() = sendMusicCommand(PlaybackCommands.SLEEP, Bundle().apply {
    putString(PlaybackCommands.ARG_MODE, "off")
})

fun PlayerConnection.setAbRepeat(aMs: Long?, bMs: Long?, enabled: Boolean) {
    sendMusicCommand(PlaybackCommands.AB_REPEAT, Bundle().apply {
        putLong(PlaybackCommands.ARG_A, aMs ?: -1L)
        putLong(PlaybackCommands.ARG_B, bMs ?: -1L)
        putBoolean(PlaybackCommands.ARG_ENABLED, enabled)
    })
}

internal fun PlayerConnection.pollServiceState() {
    val c = controller ?: return
    val args = Bundle()
    val future = c.sendCustomCommand(SessionCommand(PlaybackCommands.GET_STATE, Bundle()), args)
    future.addListener({
            runCatching {
                val result = future.get(2, TimeUnit.SECONDS)
                val extras = result.extras
                val sleepMode = when (extras.getString("sleepMode")) {
                    "minutes" -> SleepMode.MINUTES
                    "end_song" -> SleepMode.END_OF_SONG
                    "end_queue" -> SleepMode.END_OF_QUEUE
                    else -> SleepMode.OFF
                }
                val ab = AbRepeatState(
                    aMs = extras.getLong("abA", -1L).takeIf { it >= 0L },
                    bMs = extras.getLong("abB", -1L).takeIf { it >= 0L },
                    enabled = extras.getBoolean("abEnabled", false)
                )
                _state.value = _state.value.copy(
                    sleepMode = sleepMode,
                    sleepRemainingMs = extras.getLong("sleepRemaining", 0L),
                    abRepeat = ab,
                    errorMessage = extras.getString("error")?.takeIf { it.isNotBlank() }
                )
            }.onFailure { CrashLog.log("PlayerConnection", "State poll failed", it) }
        }, ContextCompat.getMainExecutor(context))
}
