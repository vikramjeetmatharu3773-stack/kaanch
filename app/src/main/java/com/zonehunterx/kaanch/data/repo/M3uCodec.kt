package com.zonehunterx.kaanch.data.repo

import com.zonehunterx.kaanch.data.db.SongEntity

data class M3uEntry(val path: String, val title: String?, val durationSec: Int?)
data class M3uDocument(val entries: List<M3uEntry>)

/** Reads and writes M3U / M3U8 text with #EXTINF metadata. */
object M3uCodec {
    fun write(songs: List<SongEntity>): String {
        val sb = StringBuilder("#EXTM3U\n")
        for (song in songs) {
            val sec = (song.durationMs / 1000L).toInt()
            sb.append("#EXTINF:").append(sec).append(',').append(song.artist.ifBlank { "Unknown" })
                .append(" - ").append(song.title).append('\n')
            sb.append(song.uri).append('\n')
        }
        return sb.toString()
    }

    fun parse(text: String): M3uDocument {
        val entries = ArrayList<M3uEntry>()
        var pendingTitle: String? = null
        var pendingDuration: Int? = null
        val clean = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        for (raw in clean.split('\n')) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#")) {
                if (line.startsWith("#EXTINF:")) {
                    val rest = line.removePrefix("#EXTINF:")
                    val comma = rest.indexOf(',')
                    val durText = (if (comma >= 0) rest.substring(0, comma) else rest).trim()
                    pendingDuration = durText.toIntOrNull()
                    val title = if (comma >= 0) rest.substring(comma + 1).trim() else null
                    pendingTitle = title?.takeIf { it.isNotEmpty() }
                }
                continue
            }
            entries += M3uEntry(line, pendingTitle, pendingDuration)
            pendingTitle = null
            pendingDuration = null
        }
        return M3uDocument(entries)
    }

    /** Resolves an M3U entry to a song: content URI first, then folder + file name, then title. */
    fun resolve(entry: M3uEntry, songs: List<SongEntity>): SongEntity? {
        val path = entry.path
        songs.firstOrNull { it.uri == path }?.let { return it }
        val name = path.substringAfterLast('/').substringAfterLast('\\').substringBefore('?')
        val folderHint = path.trimEnd('/').substringBeforeLast('/').substringAfterLast('/')
        if (name.isNotBlank()) {
            songs.firstOrNull { it.fileName.equals(name, ignoreCase = true) && folderHint.isNotBlank() && it.folder.contains(folderHint, ignoreCase = true) }?.let { return it }
            songs.firstOrNull { it.fileName.equals(name, ignoreCase = true) }?.let { return it }
        }
        val title = entry.title?.substringAfter(" - ")?.takeIf { it.isNotBlank() }
        if (title != null) songs.firstOrNull { it.title.equals(title, ignoreCase = true) }?.let { return it }
        return null
    }
}
