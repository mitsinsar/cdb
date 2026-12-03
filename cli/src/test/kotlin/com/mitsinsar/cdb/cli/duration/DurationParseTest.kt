package com.mitsinsar.cdb.cli.duration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DurationParseTest {
    @Test
    fun `parses milliseconds seconds minutes and bare seconds`() {
        val parsed = listOf("500ms", "30s", "2m", "7").map(::parseDuration)

        val expected = listOf(500L, 30_000L, 120_000L, 7_000L).map(DurationParse::Parsed)
        assertEquals(expected, parsed)
    }

    @Test
    fun `rejects a negative or unitless garbage duration`() {
        val parsed = listOf("-5s", "soon", "5h", "1.5s", "").map(::parseDuration)

        assertTrue(parsed.all { duration -> duration is DurationParse.Invalid }, "Parsed: $parsed")
    }

    @Test
    fun `names the text and the accepted forms when a duration is invalid`() {
        val parsed = parseDuration("soon")

        val expected = "\"soon\" is not a duration. Write it as 500ms, 30s or 2m; a bare number means seconds."
        assertEquals(DurationParse.Invalid(expected), parsed)
    }

    @Test
    fun `rejects a duration too long to count in milliseconds`() {
        val parsed = parseDuration("${Long.MAX_VALUE}m")

        assertTrue(parsed is DurationParse.Invalid, "Parsed: $parsed")
    }
}
