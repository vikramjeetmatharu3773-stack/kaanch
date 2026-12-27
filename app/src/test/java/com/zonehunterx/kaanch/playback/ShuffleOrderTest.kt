package com.zonehunterx.kaanch.playback

import org.junit.Test
import kotlin.random.Random

class ShuffleOrderTest {

    @Test
    fun `tracks returns same keys shuffled`() {
        val keys = listOf("a", "b", "c", "d", "e")
        val shuffled = ShuffleOrder.tracks(keys, Random(42))
        assert(shuffled.sorted() == keys) { "shuffle must preserve all keys" }
        assert(shuffled.size == keys.size) { "shuffle must not drop keys" }
    }

    @Test
    fun `tracks deterministic with same seed`() {
        val keys = listOf("a", "b", "c", "d", "e")
        assert(ShuffleOrder.tracks(keys, Random(42)) == ShuffleOrder.tracks(keys, Random(42)))
    }

    @Test
    fun `tracks empty stays empty`() {
        assert(ShuffleOrder.tracks(emptyList()) == emptyList())
    }

    @Test
    fun `tracks single stays single`() {
        assert(ShuffleOrder.tracks(listOf("only")) == listOf("only"))
    }

    @Test
    fun `albums groups by album and preserves track order`() {
        val keys = listOf("t2", "t1", "t4", "t3")
        val albumOf = mapOf("t1" to "A", "t2" to "A", "t3" to "B", "t4" to "B")
        val result = ShuffleOrder.albums(keys, { albumOf[it] ?: "" }, Random(1))
        assert(result.containsAll(listOf("t1", "t2", "t3", "t4"))) { "all tracks present" }
        val a1 = result.indexOf("t1"); val a2 = result.indexOf("t2")
        val b1 = result.indexOf("t3"); val b2 = result.indexOf("t4")
        assert(a1 < a2) { "album A tracks stay in order" }
        assert(b1 < b2) { "album B tracks stay in order" }
    }
}
