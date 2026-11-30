package dev.cdb.agent.tree

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.ThrowingSupplier
import java.time.Duration

private const val PATHOLOGICAL_LENGTH = 40
private const val DEEP_NAME_LENGTH = 50_000

class TextPatternTest {
    @Test
    fun `finds the pattern inside the name`() {
        assertTrue(containsPattern("My Row 3", Regex("Row \\d")))
    }

    @Test
    fun `does not find a pattern that is absent`() {
        assertFalse(containsPattern("My Row", Regex("Row \\d")))
    }

    @Test
    fun `gives up on a pathological pattern`() {
        val name = "a".repeat(PATHOLOGICAL_LENGTH) + "!"

        val isFound =
            assertTimeoutPreemptively(
                Duration.ofSeconds(1),
                ThrowingSupplier { containsPattern(name, Regex("(a+)+$")) },
            )

        assertFalse(isFound)
    }

    @Test
    fun `gives up when matching overflows the stack`() {
        val name = "ab".repeat(DEEP_NAME_LENGTH)

        val isFound = containsPattern(name, Regex("(?:a|b)*$"))

        assertFalse(isFound)
    }
}
