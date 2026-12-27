package com.zonehunterx.kaanch.data.repo

import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.db.SongPlayCount
import com.zonehunterx.kaanch.data.db.SongUserEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SmartCondition(
    val field: String,
    val op: String = "eq",
    val value: String = "",
    val value2: String = ""
)

@Serializable
data class SmartRules(
    val matchAll: Boolean = true,
    val conditions: List<SmartCondition> = emptyList(),
    val limit: Int = 0,
    val sortField: String = "title",
    val sortDescending: Boolean = false
)

/** Evaluates smart playlists over the in-memory library. Pure, so it is unit tested. */
object SmartPlaylistEngine {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    val fields = listOf("genre", "year", "artist", "album", "title", "folder", "plays", "rating", "favorite", "addedDaysAgo", "durationSec")
    val ops = listOf("eq", "ne", "contains", "notContains", "gt", "lt", "between")

    fun encode(rules: SmartRules): String = json.encodeToString(rules)
    fun decode(text: String?): SmartRules? =
        if (text.isNullOrBlank()) null else runCatching { json.decodeFromString<SmartRules>(text) }.getOrNull()

    fun evaluate(
        songs: List<SongEntity>,
        rules: SmartRules,
        users: Map<String, SongUserEntity> = emptyMap(),
        plays: Map<String, Int> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): List<SongEntity> {
        val filtered = songs.filter { song ->
            if (rules.conditions.isEmpty()) return@filter true
            val results = rules.conditions.map { eval(song, it, users[song.key], plays[song.key] ?: 0, nowMs) }
            if (rules.matchAll) results.all { it } else results.any { it }
        }
        val comparator = comparator(rules.sortField, users, plays)
        val sorted = if (rules.sortDescending) filtered.sortedWith(comparator.reversed()) else filtered.sortedWith(comparator)
        return if (rules.limit > 0) sorted.take(rules.limit) else sorted
    }

    private fun eval(song: SongEntity, c: SmartCondition, user: SongUserEntity?, playCount: Int, nowMs: Long): Boolean {
        if (c.field in numericFields) {
            return evalNumber(numberOf(song, c.field, user, playCount, nowMs), c)
        }
        val text = textOf(song, c.field)
        return when (c.op) {
            "eq" -> text.equals(c.value, ignoreCase = true)
            "ne" -> !text.equals(c.value, ignoreCase = true)
            "contains" -> text.contains(c.value, ignoreCase = true)
            "notContains" -> !text.contains(c.value, ignoreCase = true)
            "gt" -> text.compareTo(c.value, ignoreCase = true) > 0
            "lt" -> text.compareTo(c.value, ignoreCase = true) < 0
            "between" -> text.compareTo(c.value, ignoreCase = true) >= 0 && text.compareTo(c.value2, ignoreCase = true) <= 0
            else -> true
        }
    }

    private val numericFields = setOf("year", "plays", "rating", "favorite", "addedDaysAgo", "durationSec")

    private fun evalNumber(n: Double, c: SmartCondition): Boolean {
        val a = c.value.toDoubleOrNull() ?: return false
        return when (c.op) {
            "eq" -> n == a
            "ne" -> n != a
            "gt" -> n > a
            "lt" -> n < a
            "between" -> c.value2.toDoubleOrNull()?.let { n >= a && n <= it } ?: (n >= a)
            else -> false
        }
    }

    fun numberOf(song: SongEntity, field: String, user: SongUserEntity?, plays: Int, nowMs: Long): Double = when (field) {
        "year" -> song.year.toDouble()
        "plays" -> plays.toDouble()
        "rating" -> (user?.rating ?: 0).toDouble()
        "favorite" -> if (user?.favorite == true) 1.0 else 0.0
        "addedDaysAgo" -> ((nowMs - song.dateAdded).coerceAtLeast(0L) / 86_400_000.0)
        "durationSec" -> song.durationMs / 1000.0
        else -> 0.0
    }

    private fun textOf(song: SongEntity, field: String): String = when (field) {
        "genre" -> song.genre
        "artist" -> song.artist
        "album" -> song.album
        "title" -> song.title
        "folder" -> song.folder
        else -> ""
    }

    private fun comparator(field: String, users: Map<String, SongUserEntity>, plays: Map<String, Int>): Comparator<SongEntity> = when (field) {
        "genre", "artist", "album", "title", "folder" -> compareBy(String.CASE_INSENSITIVE_ORDER) { textOf(it, field) }
        "year" -> compareBy { it.year }
        "plays" -> compareBy { plays[it.key] ?: 0 }
        "rating" -> compareBy { users[it.key]?.rating ?: 0 }
        "addedDaysAgo" -> compareBy { it.dateAdded }
        "durationSec" -> compareBy { it.durationMs }
        else -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
    }

    fun mapPlays(rows: List<SongPlayCount>): Map<String, Int> = rows.associate { it.songKey to it.plays }
    fun mapUsers(rows: List<SongUserEntity>): Map<String, SongUserEntity> = rows.associateBy { it.songKey }
}
