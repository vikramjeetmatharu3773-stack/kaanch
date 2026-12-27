package com.zonehunterx.kaanch.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StatsDao {
    @Insert
    suspend fun insertEvent(event: PlayEventEntity): Long

    @Insert
    suspend fun insertEvents(events: List<PlayEventEntity>)

    @Query("SELECT * FROM play_event ORDER BY startedAt DESC")
    fun observeEvents(): Flow<List<PlayEventEntity>>

    @Query("SELECT * FROM play_event ORDER BY startedAt DESC")
    suspend fun getEvents(): List<PlayEventEntity>

    @Query("SELECT songKey, COUNT(*) AS plays, MAX(startedAt) AS lastPlayed FROM play_event WHERE completed = 1 GROUP BY songKey")
    fun observePlayCounts(): Flow<List<SongPlayCount>>

    @Query("SELECT songKey, COUNT(*) AS plays, MAX(startedAt) AS lastPlayed FROM play_event WHERE completed = 1 GROUP BY songKey")
    suspend fun getPlayCounts(): List<SongPlayCount>

    @Query("DELETE FROM play_event")
    suspend fun clear()
}
