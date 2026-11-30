package dev.cdb.protocol.request

import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SelectorPatternTest {
    @Test
    fun `finds no problem when the pattern compiles`() {
        assertNull(patternProblem("^Save( all)?$"))
    }

    @Test
    fun `names the pattern error when the pattern does not compile`() {
        val problem = patternProblem("a(")

        assertTrue(problem.orEmpty().contains("a("))
    }

    @Test
    fun `reports a pattern that is longer than the limit`() {
        val problem = patternProblem("a".repeat(REGEX_MAX_PATTERN_LENGTH + 1))

        assertNotNull(problem)
    }

    @Test
    fun `accepts a pattern exactly at the limit`() {
        assertNull(patternProblem("a".repeat(REGEX_MAX_PATTERN_LENGTH)))
    }
}
