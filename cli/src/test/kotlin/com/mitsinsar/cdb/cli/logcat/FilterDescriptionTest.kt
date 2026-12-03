package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.LogLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FilterDescriptionTest {
    private val everything = LogQuery(LogLevel.TRACE, grep = null, isRegex = false, isUncaughtOnly = false)

    @Test
    fun `describes the level`() {
        val description = describeFilters(everything.copy(minimumLevel = LogLevel.WARN), LOGCAT_FLAGS)

        assertEquals("--level warn", description)
    }

    @Test
    fun `describes the grep text in quotes`() {
        val description = describeFilters(everything.copy(grep = "Saved \"draft\""), LOGCAT_FLAGS)

        assertEquals("--grep \"Saved \\\"draft\\\"\"", description)
    }

    @Test
    fun `describes a regex`() {
        val description = describeFilters(everything.copy(grep = "^Saved", isRegex = true), LOGCAT_FLAGS)

        assertEquals("--grep \"^Saved\" --regex", description)
    }

    @Test
    fun `describes uncaught only`() {
        val description = describeFilters(everything.copy(isUncaughtOnly = true), LOGCAT_FLAGS)

        assertEquals("--uncaught", description)
    }

    @Test
    fun `describes every filter in the order level grep regex uncaught`() {
        val query = LogQuery(LogLevel.ERROR, grep = "boom", isRegex = true, isUncaughtOnly = true)

        val description = describeFilters(query, LOGCAT_FLAGS)

        assertEquals("--level error --grep \"boom\" --regex --uncaught", description)
    }

    @Test
    fun `describes no filter`() {
        val description = describeFilters(everything, LOGCAT_FLAGS)

        assertEquals(LogExpectationText.NO_FILTER, description)
    }
}
