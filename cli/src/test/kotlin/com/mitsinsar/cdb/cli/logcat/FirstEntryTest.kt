package com.mitsinsar.cdb.cli.logcat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FirstEntryTest {
    @Test
    fun `keeps only the first line when the next one starts an entry`() {
        val lines = listOf(sampleLine("one"), sampleLine("two"))

        assertEquals(lines.take(1), firstEntry(lines))
    }

    @Test
    fun `keeps the continuation lines of the first entry`() {
        val lines = listOf(sampleLine("boom"), sampleLine("at Main").continuing(), sampleLine("two"))

        assertEquals(lines.take(2), firstEntry(lines))
    }

    @Test
    fun `keeps nothing when there are no lines`() {
        assertEquals(emptyList<LogLine>(), firstEntry(emptyList()))
    }
}
