package com.zonehunterx.kaanch.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SleepMode { OFF, MINUTES, END_OF_SONG, END_OF_QUEUE }
data class SleepState(val mode: SleepMode = SleepMode.OFF, val remainingMs: Long = 0L)

/** Sleep timer in minutes plus end-of-song/end-of-queue, with optional fade-out. */
class SleepTimer(
    private val scope: CoroutineScope,
    private val currentVolume: () -> Float,
    private val setVolume: (Float) -> Unit,
    private val onExpire: () -> Unit,
    private val fadeMs: () -> Long
) {
    private val _state = MutableStateFlow(SleepState())
    val state: StateFlow<SleepState> = _state.asStateFlow()
    private var job: Job? = null

    fun cancel() {
        job?.cancel()
        job = null
        _state.value = SleepState()
    }

    fun startMinutes(minutes: Int) {
        job?.cancel()
        if (minutes <= 0) { cancel(); return }
        val total = minutes * 60_000L
        job = scope.launch {
            var remaining = total
            _state.value = SleepState(SleepMode.MINUTES, remaining)
            while (remaining > 0L) {
                delay(1000L)
                remaining -= 1000L
                _state.value = SleepState(SleepMode.MINUTES, remaining.coerceAtLeast(0L))
            }
            expireWithFade()
        }
    }

    fun startEndOfSong() {
        job?.cancel()
        job = null
        _state.value = SleepState(SleepMode.END_OF_SONG)
    }

    fun startEndOfQueue() {
        job?.cancel()
        job = null
        _state.value = SleepState(SleepMode.END_OF_QUEUE)
    }

    /** Called by the service on an automatic media item transition. */
    fun onTrackChanged() {
        when (_state.value.mode) {
            SleepMode.END_OF_SONG -> {
                job?.cancel()
                job = scope.launch { expireWithFade() }
            }
            else -> Unit
        }
    }

    /** Called when the queue ends while END_OF_QUEUE is active. */
    fun expireNow() {
        when (_state.value.mode) {
            SleepMode.END_OF_QUEUE -> {
                job?.cancel()
                job = scope.launch { expireWithFade() }
            }
            SleepMode.END_OF_SONG -> cancel()
            else -> Unit
        }
    }

    private suspend fun expireWithFade() {
        val start = currentVolume().coerceIn(0f, 1f)
        val duration = fadeMs().coerceIn(0L, 10_000L)
        Fader.ramp(start, 0f, duration) { setVolume(it.coerceIn(0f, 1f)) }
        onExpire()
        setVolume(start)
        _state.value = SleepState()
    }
}
