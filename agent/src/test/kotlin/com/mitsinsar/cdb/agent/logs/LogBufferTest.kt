package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.LogSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

private const val LARGE_BUFFER_CHARS = 4 * LOG_BATCH_MAX_CHARS

class LogBufferTest {
    @Test
    fun `numbers lines from one`() {
        val buffer = LogBuffer()
        buffer.append(lineOf("first"))
        buffer.append(lineOf("second"))

        val read = buffer.after(seq = 0, limit = 10)

        assertEquals(listOf(1L, 2L), read.entries.map { entry -> entry.seq })
    }

    @Test
    fun `returns lines after a cursor`() {
        val buffer = bufferWith("one", "two", "three")

        val read = buffer.after(seq = 1, limit = 10)

        assertEquals(listOf("two", "three"), read.entries.map { entry -> entry.message })
        assertFalse(read.hasMore)
    }

    @Test
    fun `evicts the oldest line past the line limit`() {
        val buffer = LogBuffer(maxEntries = 2)
        listOf("one", "two", "three").forEach { message -> buffer.append(lineOf(message)) }

        val read = buffer.after(seq = 0, limit = 10)

        assertEquals(listOf(2L to "two", 3L to "three"), read.entries.map { entry -> entry.seq to entry.message })
    }

    @Test
    fun `evicts the oldest lines past the size limit`() {
        val buffer = LogBuffer(maxChars = 10)
        buffer.append(lineOf("aaaa"))
        buffer.append(lineOf("bbbb"))
        buffer.append(lineOf("cc", stackTrace = "dddd"))

        val read = buffer.after(seq = 0, limit = 10)

        assertEquals(listOf("bbbb", "cc"), read.entries.map { entry -> entry.message })
    }

    @Test
    fun `stops a batch at the limit and reports more`() {
        val buffer = bufferWith("one", "two", "three")

        val read = buffer.after(seq = 0, limit = 2)

        assertEquals(listOf("one", "two"), read.entries.map { entry -> entry.message })
        assertTrue(read.hasMore)
    }

    @Test
    fun `stops a batch at the size limit and reports more`() {
        val buffer = LogBuffer(maxChars = LARGE_BUFFER_CHARS)
        val bigMessage = "x".repeat(LOG_BATCH_MAX_CHARS / 2 + 1)
        repeat(2) { buffer.append(lineOf(bigMessage)) }

        val read = buffer.after(seq = 0, limit = 10)

        assertEquals(listOf(1L), read.entries.map { entry -> entry.seq })
        assertTrue(read.hasMore)
    }

    @Test
    fun `returns nothing after the newest line`() {
        val buffer = bufferWith("one", "two")

        val read = buffer.after(seq = 2, limit = 10)

        assertEquals(emptyList<Long>(), read.entries.map { entry -> entry.seq })
        assertFalse(read.hasMore)
    }

    private fun bufferWith(vararg messages: String): LogBuffer {
        val buffer = LogBuffer()
        messages.forEach { message -> buffer.append(lineOf(message)) }
        return buffer
    }

    private fun lineOf(
        message: String,
        stackTrace: String? = null,
    ): CapturedLine =
        CapturedLine(
            time = Instant.EPOCH,
            source = LogSource.STDOUT,
            level = null,
            thread = "main",
            logger = null,
            message = message,
            stackTrace = stackTrace,
        )
}
