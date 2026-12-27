package com.zonehunterx.kaanch.data.repo

import com.zonehunterx.kaanch.data.db.SongEntity

data class DuplicateGroup(
    val reason: String,
    val songs: List<SongEntity>
) {
    val wastedBytes: Long get() = songs.drop(1).sumOf { it.sizeBytes }
}

/** Finds likely duplicates by identical normalised title/artist and by identical size + duration. */
object DuplicateFinder {
    fun normalizeTitle(text: String): String =
        text.lowercase()
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("\\[[^]]*]"), " ")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()

    fun find(songs: List<SongEntity>): List<DuplicateGroup> {
        val groups = ArrayList<DuplicateGroup>()
        val used = HashSet<String>()

        val byTitle = songs.filter { it.title.isNotBlank() }
            .groupBy { normalizeTitle(it.title) + "|" + normalizeTitle(it.artist) }
            .filter { it.key.substringBefore('|').isNotBlank() && it.value.size > 1 }
        for ((_, list) in byTitle) {
            val sorted = list.sortedWith(compareBy({ it.sizeBytes }, { it.folder }))
            sorted.forEach { used += it.key }
            groups += DuplicateGroup("same_title_artist", sorted)
        }

        val byFingerprint = songs.filter { it.sizeBytes > 0 && it.durationMs > 0 && it.key !in used }
            .groupBy { "${it.sizeBytes}|${it.durationMs / 1000L}" }
            .filter { it.value.size > 1 }
        for ((_, list) in byFingerprint) {
            val sorted = list.sortedWith(compareBy({ it.folder }, { it.key }))
            groups += DuplicateGroup("same_size_duration", sorted)
        }
        return groups.sortedByDescending { it.wastedBytes }
    }
}
