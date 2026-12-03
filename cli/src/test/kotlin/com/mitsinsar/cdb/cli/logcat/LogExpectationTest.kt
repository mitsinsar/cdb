package com.mitsinsar.cdb.cli.logcat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LogExpectationTest {
    @Test
    fun `meets no expectation whatever the lines`() {
        val verdicts = listOf(0, 2).map { count -> judge(LogExpectation.NONE, count) }

        assertEquals(listOf(ExpectationVerdict.Met, ExpectationVerdict.Met), verdicts)
    }

    @Test
    fun `misses an expected line when no line matched`() {
        val verdict = judge(LogExpectation.SOME_LINE, 0)

        assertEquals(ExpectationVerdict.Missed, verdict)
    }

    @Test
    fun `meets an expected line when lines matched`() {
        val verdict = judge(LogExpectation.SOME_LINE, 2)

        assertEquals(ExpectationVerdict.Met, verdict)
    }

    @Test
    fun `meets no line when no line matched`() {
        val verdict = judge(LogExpectation.NO_LINE, 0)

        assertEquals(ExpectationVerdict.Met, verdict)
    }

    @Test
    fun `misses no line when lines matched`() {
        val verdict = judge(LogExpectation.NO_LINE, 2)

        assertEquals(ExpectationVerdict.Missed, verdict)
    }
}
