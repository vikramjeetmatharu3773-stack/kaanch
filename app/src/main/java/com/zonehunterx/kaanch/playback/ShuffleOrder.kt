package com.zonehunterx.kaanch.playback

import kotlin.random.Random

/** True shuffle: Fisher-Yates over the whole queue (not a random next-item pick). */
object ShuffleOrder {
    fun tracks(keys: List<String>, random: Random = Random.Default): List<String> {
        val result = keys.toMutableList()
        for (i in result.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = result[i]
            result[i] = result[j]
            result[j] = tmp
        }
        return result
    }

    /** Album shuffle keeps tracks from one album together and in album track order. */
    fun albums(keys: List<String>, albumOf: (String) -> String, random: Random = Random.Default): List<String> {
        val grouped = keys.groupBy(albumOf)
        val albums = tracks(grouped.keys.toList(), random)
        return albums.flatMap { grouped[it].orEmpty() }
    }
}
