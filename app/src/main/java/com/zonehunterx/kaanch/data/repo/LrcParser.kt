package com.zonehunterx.kaanch.data.repo

data class LrcLine(val timeMs: Long, val text: String)

data class LrcDocument(
    val lines: List<LrcLine>,
    val plainText: String,
    val title: String? = null,
    val artist: String? = null
) {
    val synced: Boolean get() = lines.isNotEmpty()
}

/** Parses LRC (multiple timestamps per line, [mm:ss.xx]) and plain lyrics. */
object LrcParser {
    private val timeTag = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
    private val metaTag = Regex("^\\[([a-zA-Z]+):(.*)]$")

    fun parse(text: String): LrcDocument {
        val rawLines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val synced = ArrayList<LrcLine>()
        val plain = ArrayList<String>()
        var title: String? = null
        var artist: String? = null
        var offsetMs = 0L
        for (raw in rawLines) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val meta = metaTag.matchEntire(line)
            if (meta != null && timeTag.find(line) == null) {
                val key = meta.groupValues[1].lowercase()
                val value = meta.groupValues[2].trim()
                when (key) {
                    "ti" -> title = value
                    "ar" -> artist = value
                    "offset" -> offsetMs = value.toLongOrNull() ?: 0L
                }
                continue
            }
            val times = timeTag.findAll(line).toList()
            if (times.isEmpty()) {
                plain += raw.trimEnd()
                continue
            }
            val body = timeTag.replace(line, "").trim()
            for (m in times) {
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = m.groupValues[3]
                val frac = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                synced += LrcLine(min * 60_000L + sec * 1000L + frac - offsetMs, body)
            }
        }
        val sorted = synced.sortedBy { it.timeMs }
        return LrcDocument(
            lines = sorted,
            plainText = if (plain.isNotEmpty()) plain.joinToString("\n") else sorted.joinToString("\n") { it.text },
            title = title,
            artist = artist
        )
    }

    fun formatTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val min = safe / 60_000L
        val sec = (safe % 60_000L) / 1000L
        val centis = (safe % 1000L) / 10L
        return "%02d:%02d.%02d".format(min, sec, centis)
    }

    fun encodeLine(timeMs: Long, text: String): String = "[${formatTime(timeMs)}]$text"
}
