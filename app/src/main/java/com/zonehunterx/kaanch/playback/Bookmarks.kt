package com.zonehunterx.kaanch.playback

import com.zonehunterx.kaanch.data.db.BookmarkEntity

/** Validation and display helpers for song position bookmarks. */
object Bookmarks {
    fun isValid(positionMs: Long, durationMs: Long): Boolean =
        positionMs >= 0L && (durationMs <= 0L || positionMs < durationMs)

    fun create(songKey: String, positionMs: Long, label: String): BookmarkEntity =
        BookmarkEntity(songKey = songKey, positionMs = positionMs.coerceAtLeast(0L), label = label.trim().ifEmpty { format(positionMs) })

    fun sorted(list: List<BookmarkEntity>): List<BookmarkEntity> = list.sortedBy { it.positionMs }

    fun format(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
}
