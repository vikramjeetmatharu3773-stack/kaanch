package com.zonehunterx.kaanch.ui.component

import org.junit.Test

class FormatTest {

    @Test
    fun `formatTime seconds only`() {
        assert(formatTime(5000) == "0:05")
        assert(formatTime(61000) == "1:01")
        assert(formatTime(0) == "0:00")
    }

    @Test
    fun `formatTime hours`() {
        assert(formatTime(3661000) == "1:01:01")
    }

    @Test
    fun `formatTime clamps negative`() {
        assert(formatTime(-500) == "0:00")
    }

    @Test
    fun `formatBytes KB MB GB`() {
        assert(formatBytes(500) == "0 KB")
        assert(formatBytes(2048) == "2 KB")
        assert(formatBytes(1_500_000) == "1.4 MB")
        assert(formatBytes(3L * 1024 * 1024 * 1024) == "3.00 GB")
    }
}
