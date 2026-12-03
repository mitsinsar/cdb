package com.mitsinsar.cdb.protocol.request

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.ThrowingSupplier
import java.time.Duration

private const val PATHOLOGICAL_LENGTH = 40
private const val DEEP_NAME_LENGTH = 50_000

class PatternSearchTest {
    @Test
    fun `finds the pattern inside the name`() {
        assertTrue(PatternSearch(Regex("Row \\d")).isFoundIn("My Row 3"))
    }

    @Test
    fun `does not find a pattern that is absent`() {
        assertFalse(PatternSearch(Regex("Row \\d")).isFoundIn("My Row"))
    }

    @Test
    fun `refuses a pathological pattern naming it`() {
        val name = "a".repeat(PATHOLOGICAL_LENGTH) + "!"
        val search = PatternSearch(Regex("(.*a){8}b"))

        val refusal =
            assertTimeoutPreemptively(
                Duration.ofSeconds(1),
                ThrowingSupplier { assertThrows(PatternTooExpensiveException::class.java) { search.isFoundIn(name) } },
            )

        assertEquals("(.*a){8}b", refusal.pattern)
    }

    @Test
    fun `does not match a name when matching overflows the stack`() {
        val name = "ab".repeat(DEEP_NAME_LENGTH)

        val isFound = PatternSearch(Regex("(?:a|b)*$")).isFoundIn(name)

        assertFalse(isFound)
    }
}
