package com.zonehunterx.kaanch.ui.theme

import androidx.compose.ui.graphics.Color

/** Brand palette from docs/03-UI-UX.md: deep indigo cloth with marigold, rani pink and teal threads. */
object MusicColors {
    val BaseDark = Color(0xFF141A33)
    val RaisedDark = Color(0xFF202848)
    val OnDark = Color(0xFFE9EDF7)
    val BaseLight = Color(0xFFEEF1F8)
    val RaisedLight = Color(0xFFFFFFFF)
    val OnLight = Color(0xFF171C33)
    val Marigold = Color(0xFFF5A524)
    val MarigoldLight = Color(0xFF8A5300)
    val Rani = Color(0xFFF06292)
    val RaniLight = Color(0xFFB4235A)
    val Teal = Color(0xFF4DD0BD)
    val TealLight = Color(0xFF00695C)
    val AmoledBase = Color(0xFF000000)
    val Danger = Color(0xFFFF6B6B)
}

val SeedMarigold: Color = MusicColors.Marigold
val SeedRani: Color = MusicColors.Rani
val SeedTeal: Color = MusicColors.Teal

/** Parses #RRGGBB or #AARRGGBB; returns null when the text is not a valid colour. */
fun parseHexColor(text: String): Color? {
    val clean = text.trim().removePrefix("#")
    val value = clean.toLongOrNull(16) ?: return null
    return try {
        when (clean.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> null
        }
    } catch (t: IllegalArgumentException) {
        null
    }
}
