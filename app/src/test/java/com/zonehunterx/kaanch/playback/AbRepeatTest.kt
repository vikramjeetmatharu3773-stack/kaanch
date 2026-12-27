package com.zonehunterx.kaanch.playback

import org.junit.Test

class AbRepeatTest {

    @Test
    fun `jumpTarget null when disabled`() {
        assert(AbRepeatLogic.jumpTarget(1000, AbRepeatState(aMs = 100L, bMs = 500L, enabled = false)) == null)
    }

    @Test
    fun `jumpTarget null when position before B`() {
        assert(AbRepeatLogic.jumpTarget(400, AbRepeatState(aMs = 100L, bMs = 500L, enabled = true)) == null)
    }

    @Test
    fun `jumpTarget returns A when at B`() {
        assert(AbRepeatLogic.jumpTarget(500, AbRepeatState(aMs = 100L, bMs = 500L, enabled = true)) == 100L)
    }

    @Test
    fun `jumpTarget null when A missing`() {
        assert(AbRepeatLogic.jumpTarget(500, AbRepeatState(bMs = 500L, enabled = true)) == null)
    }

    @Test
    fun `setA clamps negative and clears enabled`() {
        val s = AbRepeatLogic.setA(AbRepeatState(aMs = 50L, bMs = 500L, enabled = true), -100L)
        assert(s.aMs == 0L) { "clamped to 0" }
        assert(s.enabled == false) { "disabled after setA" }
        assert(s.bMs == 500L) { "B preserved" }
    }

    @Test
    fun `setA removes B when B not greater than A`() {
        val s = AbRepeatLogic.setA(AbRepeatState(aMs = 100L, bMs = 50L, enabled = true), 200L)
        assert(s.aMs == 200L)
        assert(s.bMs == null) { "B removed when B <= A" }
    }

    @Test
    fun `setB enables only when A exists and B is greater than A`() {
        val s1 = AbRepeatLogic.setB(AbRepeatState(), 100L)
        assert(s1.enabled == false) { "no A, not enabled" }

        val s2 = AbRepeatLogic.setB(AbRepeatState(aMs = 100L), 50L)
        assert(s2.enabled == false) { "B <= A, not enabled" }

        val s3 = AbRepeatLogic.setB(AbRepeatState(aMs = 100L), 200L)
        assert(s3.enabled == true) { "B > A, enabled" }
        assert(s3.bMs == 200L)
    }

    @Test
    fun `isComplete true when A and B set and B is greater than A`() {
        assert(AbRepeatState(aMs = 100L, bMs = 200L, enabled = true).isComplete)
        assert(!AbRepeatState(aMs = 100L, bMs = null, enabled = true).isComplete)
        assert(!AbRepeatState(aMs = 200L, bMs = 100L, enabled = true).isComplete)
    }
}
