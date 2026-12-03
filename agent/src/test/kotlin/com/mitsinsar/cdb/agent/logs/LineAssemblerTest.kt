package com.mitsinsar.cdb.agent.logs

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

class LineAssemblerTest {
    private val lines = mutableListOf<String>()

    @Test
    fun `emits a line at each newline`() {
        val assembler = assemblerFor(StandardCharsets.UTF_8)

        assembler.acceptAll("one\ntwo\n".toByteArray(StandardCharsets.UTF_8))

        assertEquals(listOf("one", "two"), lines)
    }

    @Test
    fun `keeps a partial line until its newline`() {
        val assembler = assemblerFor(StandardCharsets.UTF_8)

        assembler.acceptAll("par".toByteArray(StandardCharsets.UTF_8))
        val linesBeforeNewline = lines.toList()
        assembler.acceptAll("tial\n".toByteArray(StandardCharsets.UTF_8))

        assertEquals(emptyList<String>(), linesBeforeNewline)
        assertEquals(listOf("partial"), lines)
    }

    @Test
    fun `drops the carriage return before a newline`() {
        val assembler = assemblerFor(StandardCharsets.UTF_8)

        assembler.acceptAll("windows\r\n".toByteArray(StandardCharsets.UTF_8))

        assertEquals(listOf("windows"), lines)
    }

    @Test
    fun `cuts a long line into pieces`() {
        val assembler = assemblerFor(StandardCharsets.UTF_8)

        assembler.acceptAll(("a".repeat(LOG_LINE_MAX_BYTES) + "bc\n").toByteArray(StandardCharsets.UTF_8))

        assertEquals(listOf("a".repeat(LOG_LINE_MAX_BYTES), "bc"), lines)
    }

    @Test
    fun `decodes with the given charset`() {
        val assembler = assemblerFor(StandardCharsets.ISO_8859_1)

        assembler.acceptAll("café\n".toByteArray(StandardCharsets.ISO_8859_1))

        assertEquals(listOf("café"), lines)
    }

    private fun assemblerFor(charset: Charset): LineAssembler = LineAssembler(charset) { line -> lines.add(line) }

    private fun LineAssembler.acceptAll(bytes: ByteArray) = accept(bytes, 0, bytes.size)
}
