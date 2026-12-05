package com.mitsinsar.cdb.protocol.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class QuotedTextTest {
    @Test
    fun `wraps plain text in double quotes`() {
        assertEquals("\"Save\"", doubleQuoted("Save"))
    }

    @Test
    fun `escapes quotes and backslashes`() {
        assertEquals("\"a\\\"b\\\\c\"", doubleQuoted("a\"b\\c"))
    }

    @Test
    fun `escapes tabs carriage returns and newlines`() {
        assertEquals("\"a\\tb\\rc\\nd\"", doubleQuoted("a\tb\rc\nd"))
    }

    @Test
    fun `quotes empty text`() {
        assertEquals("\"\"", doubleQuoted(""))
    }

    @Test
    fun `escapes without adding quotes`() {
        assertEquals("a\\\"b", escapedForDoubleQuotes("a\"b"))
    }
}
