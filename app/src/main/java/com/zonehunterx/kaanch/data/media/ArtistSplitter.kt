package com.zonehunterx.kaanch.data.media

/**
 * Splits multi-artist tags ("A; B", "A feat. B") using the separators chosen in settings.
 * Names listed as exceptions (for example "Simon & Garfunkel") are never split.
 */
object ArtistSplitter {
    fun split(
        artist: String,
        enabled: Boolean = true,
        separators: List<String> = listOf(";", "/", "&"),
        exceptions: List<String> = emptyList()
    ): List<String> {
        val raw = artist.trim()
        if (raw.isEmpty()) return emptyList()
        if (!enabled || separators.isEmpty()) return listOf(raw)

        var work = raw
        val tokens = mutableMapOf<String, String>()
        exceptions.filter { it.isNotBlank() }.forEachIndexed { index, name ->
            val token = "\u0001$index\u0001"
            if (work.contains(name, ignoreCase = true)) {
                work = work.replace(name, token, ignoreCase = true)
                tokens[token] = name
            }
        }
        var parts = listOf(work)
        for (sep in separators) {
            val trimmedSep = sep.trim()
            if (trimmedSep.isEmpty()) continue
            val boundary = if (trimmedSep.last().isLetter()) "\\b" else ""
            val regex = Regex("\\s*" + Regex.escape(trimmedSep) + boundary + "\\s*", RegexOption.IGNORE_CASE)
            parts = parts.flatMap { it.split(regex) }
        }
        return parts.map { part ->
            var restored = part
            tokens.forEach { (token, name) -> restored = restored.replace(token, name) }
            restored.trim().trim(';', '/', '&', ',', '-')
        }.filter { it.isNotEmpty() }.distinct()
    }
}
