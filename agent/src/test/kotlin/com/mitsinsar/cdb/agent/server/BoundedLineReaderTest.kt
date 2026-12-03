package com.mitsinsar.cdb.agent.server

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream

private const val MAX_TEST_LINE_BYTES = 8

class BoundedLineReaderTest {
    @Test
    fun `reads lines up to the limit one at a time`() {
        val reader = readerOf("12345678\nabc\n")

        val reads = listOf(reader.readLine(), reader.readLine(), reader.readLine())

        assertEquals(listOf(LineRead.Line("12345678"), LineRead.Line("abc"), LineRead.EndOfStream), reads)
    }

    @Test
    fun `reports too long when a line passes the limit`() {
        val read = readerOf("123456789\n").readLine()

        assertEquals(LineRead.TooLong, read)
    }

    @Test
    fun `returns the last line when the stream ends without a newline`() {
        val read = readerOf("héllo").readLine()

        assertEquals(LineRead.Line("héllo"), read)
    }

    private fun readerOf(text: String): BoundedLineReader =
        BoundedLineReader(ByteArrayInputStream(text.toByteArray(Charsets.UTF_8)), MAX_TEST_LINE_BYTES)
}
