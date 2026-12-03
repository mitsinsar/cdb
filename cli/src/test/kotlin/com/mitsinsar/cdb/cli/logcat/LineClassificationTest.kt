package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.LogLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LineClassificationTest {
    @Test
    fun `reads a logback line's level`() {
        val line = "10:42:03.120 [main] WARN  com.example.Repository - cache miss for 42"

        assertEquals(LogLevel.WARN, levelWordIn(line))
    }

    @Test
    fun `reads the second line of a jul console record`() {
        assertEquals(LogLevel.ERROR, levelWordIn("SEVERE: could not open the database"))
    }

    @Test
    fun `reads every level word`() {
        val expected =
            mapOf(
                "TRACE" to LogLevel.TRACE,
                "FINEST" to LogLevel.TRACE,
                "FINER" to LogLevel.TRACE,
                "DEBUG" to LogLevel.DEBUG,
                "FINE" to LogLevel.DEBUG,
                "CONFIG" to LogLevel.DEBUG,
                "INFO" to LogLevel.INFO,
                "WARN" to LogLevel.WARN,
                "WARNING" to LogLevel.WARN,
                "ERROR" to LogLevel.ERROR,
                "SEVERE" to LogLevel.ERROR,
                "FATAL" to LogLevel.ERROR,
            )

        val actual = expected.keys.associateWith { word -> levelWordIn("[$word] something happened") }

        assertEquals(expected, actual)
    }

    @Test
    fun `ignores a level word in lower case`() {
        assertNull(levelWordIn("an error happened"))
    }

    @Test
    fun `ignores a level word past the search length`() {
        val line = "x".repeat(LEVEL_WORD_SEARCH_CHARS) + " ERROR"

        assertNull(levelWordIn(line))
    }

    @Test
    fun `ignores a level word inside another word`() {
        assertNull(levelWordIn("INFORMATION about the build"))
    }

    @Test
    fun `ignores a level word cut by the search length`() {
        val line = "x".repeat(LEVEL_WORD_SEARCH_CHARS - "INFO".length) + " INFORMATION"

        assertNull(levelWordIn(line))
    }

    @Test
    fun `marks a thread exception header`() {
        assertTrue(isUncaughtHeader("Exception in thread \"main\" java.lang.IllegalStateException: boom"))
        assertFalse(isUncaughtHeader("An Exception in thread \"main\""))
    }

    @Test
    fun `reads caused by and more lines as continuations`() {
        val continuations =
            listOf(
                "\tat com.example.Screen.onClick(Screen.kt:31)",
                "Caused by: java.io.IOException: disk full",
                "\tSuppressed: java.lang.RuntimeException: close failed",
                "\t... 12 more",
            )

        assertTrue(continuations.all(::isStackTraceContinuation))
    }

    @Test
    fun `reads a plain line as no continuation`() {
        assertFalse(isStackTraceContinuation("at the end of the day"))
        assertFalse(isStackTraceContinuation("cdb-sample: ready"))
    }
}
