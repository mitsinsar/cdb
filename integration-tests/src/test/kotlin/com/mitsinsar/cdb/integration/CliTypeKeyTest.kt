package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val TYPED_TEXT = "hello"
private const val BAD_USAGE_EXIT_CODE = 2
private const val FIELD_TIMEOUT_MS = 5_000L

class CliTypeKeyTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `types and presses enter through the cli`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (typed, pressed, waited) =
            withSearchField(sample, cdbHome) {
                Triple(
                    runCli(cdbHome, listOf("type", TYPED_TEXT, "--into", SEARCH_FIELD_NAME)),
                    runCli(cdbHome, listOf("key", "Enter")),
                    runCli(cdbHome, listOf("wait", "Searched: $TYPED_TEXT")),
                )
            }

        assertSucceeded(typed, "Typed 5 characters into ")
        assertSucceeded(pressed, "Pressed Enter")
        assertEquals(0, waited.statusCode, "Stderr: ${waited.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `clears a field without typing`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (cleared, isEmpty) =
            withSearchField(sample, cdbHome) { app ->
                runCli(cdbHome, listOf("type", TYPED_TEXT, "--into", SEARCH_FIELD_NAME))
                val holdsText = awaitFieldValue(app, SEARCH_FIELD_NAME, TYPED_TEXT) == TYPED_TEXT
                check(holdsText) { "The field never held $TYPED_TEXT" }
                val cleared = runCli(cdbHome, listOf("type", "", "--clear", "--into", SEARCH_FIELD_NAME))
                cleared to awaitCondition(FIELD_TIMEOUT_MS) { readNamedValue(app, SEARCH_FIELD_NAME).isNullOrEmpty() }
            }

        assertEquals(0, cleared.statusCode, "Stderr: ${cleared.stderr}")
        assertTrue(cleared.stdout.startsWith("Cleared "), "Stdout: ${cleared.stdout}")
        assertTrue(isEmpty, "The field still holds text")
    }

    @Test
    fun `exits two for an unknown key name`(
        @TempDir cdbHome: Path,
    ) {
        val result = runCli(cdbHome, listOf("key", "entr"))

        assertEquals(BAD_USAGE_EXIT_CODE, result.statusCode)
        assertEquals("", result.stdout)
        assertTrue(result.stderr.contains("\"entr\" is not a key."), "Stderr: ${result.stderr}")
    }

    private fun assertSucceeded(
        result: CliktCommandTestResult,
        expectedStart: String,
    ) {
        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.startsWith(expectedStart), "Stdout: ${result.stdout}")
        assertFalse(result.stdout.contains(TYPED_TEXT), "Stdout: ${result.stdout}")
    }
}
