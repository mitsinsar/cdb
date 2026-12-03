package com.mitsinsar.cdb.cli

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DurationTextTest {
    @Test
    fun `writes elapsed time in seconds with one decimal`() {
        val texts = listOf(0L, 340L, 6_400L, 15_012L).map(DurationText::elapsed)

        assertEquals(listOf("0.0s", "0.3s", "6.4s", "15.0s"), texts)
    }

    @Test
    fun `writes an uptime in hours minutes and seconds`() {
        val texts = listOf(45_000L, 192_000L, 3_723_000L).map(DurationText::uptime)

        assertEquals(listOf("45s", "3m 12s", "1h 2m 3s"), texts)
    }

    @Test
    fun `leaves out a zero unit of an uptime`() {
        val texts = listOf(7_205_000L, 3_600_000L, 120_000L).map(DurationText::uptime)

        assertEquals(listOf("2h 5s", "1h", "2m"), texts)
    }

    @Test
    fun `writes an uptime under a second as zero seconds`() {
        val text = DurationText.uptime(999L)

        assertEquals("0s", text)
    }
}
