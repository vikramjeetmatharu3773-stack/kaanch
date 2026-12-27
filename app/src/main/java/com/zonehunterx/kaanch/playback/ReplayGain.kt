package com.zonehunterx.kaanch.playback

import kotlin.math.pow

/** ReplayGain track/album gain with preamp and a peak clipping guard. */
object ReplayGain {
    const val MODE_OFF = "off"
    const val MODE_TRACK = "track"
    const val MODE_ALBUM = "album"
    const val MAX_GAIN = 4f
    const val PEAK_CEILING = 0.98f

    fun computeGain(
        mode: String,
        trackDb: Float?,
        albumDb: Float?,
        preampDb: Float,
        trackPeak: Float? = null,
        albumPeak: Float? = null
    ): Float {
        if (mode == MODE_OFF) return 1f
        val useAlbum = mode == MODE_ALBUM
        val db = (if (useAlbum) albumDb else trackDb) ?: return 1f
        val preamp = preampDb.coerceIn(-24f, 24f)
        var gain = 10f.pow((db.coerceIn(-40f, 40f) + preamp) / 20f)
        val peak = (if (useAlbum) albumPeak else trackPeak)?.takeIf { it > 0f }
        if (peak != null && peak * gain > PEAK_CEILING) {
            gain = PEAK_CEILING / peak
        }
        if (!gain.isFinite() || gain <= 0f) return 1f
        return gain.coerceAtMost(MAX_GAIN)
    }
}
