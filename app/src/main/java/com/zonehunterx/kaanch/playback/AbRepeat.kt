package com.zonehunterx.kaanch.playback

data class AbRepeatState(val aMs: Long? = null, val bMs: Long? = null, val enabled: Boolean = false) {
    val isComplete: Boolean get() = aMs != null && bMs != null && bMs > aMs
}

/** A-B repeat logic, pure so the jump rule is unit tested. */
object AbRepeatLogic {
    /** Returns the position to seek to when playback reaches B, or null when no jump is needed. */
    fun jumpTarget(positionMs: Long, state: AbRepeatState): Long? {
        val a = state.aMs ?: return null
        val b = state.bMs ?: return null
        return if (state.enabled && b > a && positionMs >= b) a else null
    }

    fun setA(state: AbRepeatState, positionMs: Long): AbRepeatState {
        val pos = positionMs.coerceAtLeast(0L)
        return state.copy(aMs = pos, bMs = state.bMs?.takeIf { it > pos }, enabled = false)
    }

    fun setB(state: AbRepeatState, positionMs: Long): AbRepeatState {
        val a = state.aMs ?: 0L
        return state.copy(bMs = positionMs.coerceAtLeast(0L), enabled = state.aMs != null && positionMs > a)
    }
}
