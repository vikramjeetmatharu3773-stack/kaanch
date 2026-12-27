package com.zonehunterx.kaanch.ui.component

import java.util.Locale

/** Formats milliseconds as m:ss or h:mm:ss. */
fun formatTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L)
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (h > 0L) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%d:%02d", m, s)
}

/** Formats a byte count as KB/MB/GB. */
fun formatBytes(bytes: Long): String {
    val kb = bytes / 1024.0
    return when {
        kb >= 1024 * 1024 -> String.format(Locale.US, "%.2f GB", kb / 1024 / 1024)
        kb >= 1024 -> String.format(Locale.US, "%.1f MB", kb / 1024)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}

/** First letter used for fast scroll grouping; non-Latin and symbols go under '#'. */
fun indexLetter(text: String): Char {
    val c = text.trim().firstOrNull() ?: return '#'
    val up = c.uppercaseChar()
    return if (up in 'A'..'Z') up else '#'
}

fun formatDateTime(ms: Long): String {
    if (ms <= 0L) return ""
    val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    return fmt.format(java.util.Date(ms))
}
