package com.zonehunterx.kaanch.playback

import androidx.media3.common.Player

object PlaybackCommands {
    const val SLEEP = "com.zonehunterx.kaanch.action.SLEEP"
    const val AB_REPEAT = "com.zonehunterx.kaanch.action.AB_REPEAT"
    const val GET_STATE = "com.zonehunterx.kaanch.action.GET_STATE"
    const val ARG_MINUTES = "minutes"
    const val ARG_MODE = "mode"
    const val ARG_FADE = "fadeMs"
    const val ARG_A = "aMs"
    const val ARG_B = "bMs"
    const val ARG_ENABLED = "enabled"
}

data class PlayerUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val playbackState: Int = Player.STATE_IDLE,
    val currentKey: String? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val queueKeys: List<String> = emptyList(),
    val currentIndex: Int = 0,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffleMode: String = "off",
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val sleepMode: SleepMode = SleepMode.OFF,
    val sleepRemainingMs: Long = 0L,
    val abRepeat: AbRepeatState = AbRepeatState(),
    val errorMessage: String? = null,
    val message: String? = null
) {
    val shuffleEnabled: Boolean get() = shuffleMode != "off"
}

object PlayerConstants {
    const val WINDOW = 500
}
