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
        assert(ShuffleOrder.tracks(emptyList<String>()) == emptyList<String>())
    }

    @Test
    fun `tracks single stays single`() {
        assert(ShuffleOrder.tracks(listOf("only")) == listOf("only"))
    }

    @Test
    fun `albums keeps each album contiguous`() {
        val keys = listOf("t1", "t2", "t3", "t4", "t5", "t6")
        val albumOf = mapOf("t1" to "A", "t2" to "A", "t3" to "B", "t4" to "B", "t5" to "C", "t6" to "C")
        val result = ShuffleOrder.albums(keys, { albumOf[it] ?: "" }, Random(1))
        assert(result.sorted() == keys.sorted()) { "all tracks present" }
        // Each album's tracks must appear as one unbroken run.
        for (album in listOf("A", "B", "C")) {
            val members = keys.filter { albumOf[it] == album }
            val indices = result.map { it to (albumOf[it] == album) }.filter { it.second }.map { result.indexOf(it.first) }
            val first = indices.min(); val last = indices.max()
            val between = result.subList(first, last + 1).count { albumOf[it] == album }
            assert(between == members.size) { "album $album not contiguous" }
        }
    }

    @Test
    fun `albums preserves relative order inside each album`() {
        val keys = listOf("t1", "t2", "t3", "t4")
        val albumOf = mapOf("t1" to "A", "t2" to "A", "t3" to "B", "t4" to "B")
        val result = ShuffleOrder.albums(keys, { albumOf[it] ?: "" }, Random(7))
        val a = result.filter { albumOf[it] == "A" }
        val b = result.filter { albumOf[it] == "B" }
        assert(a == listOf("t1", "t2")) { "album A order preserved, got $a" }
        assert(b == listOf("t3", "t4")) { "album B order preserved, got $b" }
    }
}
