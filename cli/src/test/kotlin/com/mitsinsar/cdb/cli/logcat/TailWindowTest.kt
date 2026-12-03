package com.mitsinsar.cdb.cli.logcat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TailWindowTest {
    private val lines = listOf(sampleLine("one"), sampleLine("two"), sampleLine("three"))

    @Test
    fun `keeps the last lines`() {
        assertEquals(lines.drop(1), lastLines(lines, 2))
    }

    @Test
    fun `keeps everything without a count`() {
        assertEquals(lines, lastLines(lines, null))
    }

    @Test
    fun `keeps nothing for zero`() {
        assertEquals(emptyList<LogLine>(), lastLines(lines, 0))
    }
}
