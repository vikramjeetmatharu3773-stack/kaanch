package com.zonehunterx.kaanch.data.repo

import com.zonehunterx.kaanch.data.db.MusicDatabase
import com.zonehunterx.kaanch.data.db.PlayEventEntity
import com.zonehunterx.kaanch.data.db.SongEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class ArtistStat(val artist: String, val plays: Int, val listenedMs: Long)
data class MonthStat(val year: Int, val month: Int, val plays: Int, val listenedMs: Long)
data class StatsSummary(
    val totalPlays: Int = 0,
    val totalListenedMs: Long = 0,
    val topSongs: List<Pair<SongEntity, Int>> = emptyList(),
    val topArtists: List<ArtistStat> = emptyList(),
    val byMonth: List<MonthStat> = emptyList(),
    val yearPlays: Int = 0,
    val yearListenedMs: Long = 0
)

/** Local-only listening history and computed stats. */
class StatsRepository(private val db: MusicDatabase, scope: CoroutineScope) {
    private val statsDao = db.statsDao()
    private val songDao = db.songDao()

    val events: StateFlow<List<PlayEventEntity>> = statsDao.observeEvents()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    suspend fun recordPlay(songKey: String, playedMs: Long, completed: Boolean, startedAt: Long = System.currentTimeMillis()) {
        statsDao.insertEvent(
            PlayEventEntity(songKey = songKey, startedAt = startedAt, playedMs = playedMs.coerceAtLeast(0L), completed = completed)
        )
    }

    suspend fun clear() = statsDao.clear()

    suspend fun summary(now: Long = System.currentTimeMillis(), year: Int? = null): StatsSummary {
        val events = statsDao.getEvents()
        val songs = songDao.getPresent().associateBy { it.key }
        val byId = events.groupBy { it.songKey }
        val topSongs = byId.entries
            .mapNotNull { (key, list) -> songs[key]?.let { it to list.size } }
            .sortedByDescending { it.second }
            .take(10)
        val byArtist = events.mapNotNull { e -> songs[e.songKey]?.artist?.takeIf { it.isNotBlank() }?.let { it to e } }
            .groupBy({ it.first }, { it.second })
            .map { (artist, list) -> ArtistStat(artist, list.size, list.sumOf { it.playedMs }) }
            .sortedByDescending { it.plays }
            .take(10)
        val cal = Calendar.getInstance()
        val byMonth = events.groupBy { e ->
            cal.timeInMillis = e.startedAt
            cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
        }.map { (ym, list) -> MonthStat(ym.first, ym.second, list.size, list.sumOf { it.playedMs }) }
            .sortedWith(compareBy({ it.year }, { it.month }))
        val selectedYear = year ?: Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.YEAR)
        val inYear = events.filter { e ->
            cal.timeInMillis = e.startedAt
            cal.get(Calendar.YEAR) == selectedYear
        }
        return StatsSummary(
            totalPlays = events.size,
            totalListenedMs = events.sumOf { it.playedMs },
            topSongs = topSongs,
            topArtists = byArtist,
            byMonth = byMonth,
            yearPlays = inYear.size,
            yearListenedMs = inYear.sumOf { it.playedMs }
        )
    }
}
