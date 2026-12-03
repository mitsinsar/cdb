package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.LogEntry
import com.mitsinsar.cdb.protocol.response.LogLevel
import com.mitsinsar.cdb.protocol.response.LogSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

private const val TIME = "2026-12-01T09:42:03.120Z"

class LineClassifierTest {
    private val classifier = LineClassifier()

    @Test
    fun `reads a logback line's level`() {
        val line = classifier.classify(textLine(LineSource.STDOUT, "10:42:03 [main] ERROR c.e.Repository - failed"))

        assertEquals(LogLevel.ERROR, line.level)
    }

    @Test
    fun `reads the second line of a jul console record`() {
        classifier.classify(textLine(LineSource.STDERR, "Dec 01, 2026 10:42:03 AM com.example.Main start"))

        val line = classifier.classify(textLine(LineSource.STDERR, "INFO: started"))

        assertEquals(LogLevel.INFO, line.level)
    }

    @Test
    fun `marks a thread exception header as an uncaught error`() {
        val line = classifier.classify(textLine(LineSource.STDERR, "Exception in thread \"main\" java.lang.Error"))

        assertEquals(LogLevel.ERROR, line.level)
        assertTrue(line.isUncaught)
        assertFalse(line.isContinuation)
    }

    @Test
    fun `gives a stack trace line the level of the line before it`() {
        classifier.classify(textLine(LineSource.STDERR, "Exception in thread \"main\" java.lang.Error"))

        val line = classifier.classify(textLine(LineSource.STDERR, "\tat com.example.Main.main(Main.kt:3)"))

        assertEquals(LogLevel.ERROR, line.level)
        assertTrue(line.isUncaught)
        assertTrue(line.isContinuation)
    }

    @Test
    fun `follows the line before only on the same stream`() {
        classifier.classify(textLine(LineSource.STDOUT, "DEBUG loading"))
        classifier.classify(textLine(LineSource.STDERR, "Exception in thread \"main\" java.lang.Error"))

        val line = classifier.classify(textLine(LineSource.STDOUT, "\tat com.example.Main.main(Main.kt:3)"))

        assertEquals(LogLevel.DEBUG, line.level)
        assertFalse(line.isUncaught)
        assertTrue(line.isContinuation)
    }

    @Test
    fun `reads caused by and more lines as continuations`() {
        classifier.classify(textLine(LineSource.LOG, "WARN retrying"))

        val causedBy = classifier.classify(textLine(LineSource.LOG, "Caused by: java.io.IOException: disk full"))
        val more = classifier.classify(textLine(LineSource.LOG, "\t... 3 more"))

        assertEquals(listOf(LogLevel.WARN, LogLevel.WARN), listOf(causedBy.level, more.level))
        assertTrue(causedBy.isContinuation && more.isContinuation)
    }

    @Test
    fun `reads a stack trace line with nothing before it as its own line`() {
        val line = classifier.classify(textLine(LineSource.STDERR, "\tat com.example.Main.main(Main.kt:3)"))

        assertEquals(LogLevel.WARN, line.level)
        assertFalse(line.isContinuation)
    }

    @Test
    fun `ignores a level word in lower case`() {
        val line = classifier.classify(textLine(LineSource.STDOUT, "an error happened"))

        assertEquals(LogLevel.INFO, line.level)
    }

    @Test
    fun `ignores a level word past the search length`() {
        val text = "x".repeat(LEVEL_WORD_SEARCH_CHARS) + " ERROR"

        val line = classifier.classify(textLine(LineSource.STDOUT, text))

        assertEquals(LogLevel.INFO, line.level)
    }

    @Test
    fun `ignores a level word inside another word`() {
        val line = classifier.classify(textLine(LineSource.STDERR, "INFORMATION follows"))

        assertEquals(LogLevel.WARN, line.level)
    }

    @Test
    fun `takes info for a plain stdout line`() {
        val line = classifier.classify(textLine(LineSource.STDOUT, "cdb-sample: ready"))

        assertEquals(LogLevel.INFO, line.level)
    }

    @Test
    fun `takes warn for a plain stderr line`() {
        val line = classifier.classify(textLine(LineSource.STDERR, "cdb-sample: something odd"))

        assertEquals(LogLevel.WARN, line.level)
    }

    @Test
    fun `takes info for a plain launch log line`() {
        val line = classifier.classify(textLine(LineSource.LOG, "cdb-sample: ready"))

        assertEquals(LogLevel.INFO, line.level)
        assertEquals(LineSource.LOG, line.source)
    }

    @Test
    fun `keeps the level of a logging entry`() {
        val entry = sampleEntry(LogSource.JUL, LogLevel.DEBUG).copy(logger = "com.example", message = "ERROR here")

        val line = classifier.fromEntry(entry)

        assertEquals(LogLevel.DEBUG, line.level)
        assertEquals(LineSource.JUL, line.source)
        assertEquals("com.example", line.logger)
        assertEquals(Instant.parse(TIME), line.time)
    }

    @Test
    fun `keeps an unknown level from a later agent`() {
        val line = classifier.fromEntry(sampleEntry(LogSource.UNKNOWN, LogLevel.UNKNOWN))

        assertEquals(LogLevel.UNKNOWN, line.level)
        assertEquals(LineSource.UNKNOWN, line.source)
    }

    @Test
    fun `marks an uncaught entry with its stack trace`() {
        val entry =
            sampleEntry(LogSource.UNCAUGHT, LogLevel.ERROR).copy(stackTrace = "java.lang.Error\n\tat Main.main\n")

        val line = classifier.fromEntry(entry)

        assertTrue(line.isUncaught)
        assertEquals("java.lang.Error\n\tat Main.main", line.stackTrace)
    }

    @Test
    fun `classifies a stream entry from its text`() {
        val line = classifier.fromEntry(sampleEntry(LogSource.STDERR, null).copy(message = "plain"))

        assertEquals(LogLevel.WARN, line.level)
        assertEquals("main", line.thread)
        assertEquals(7L, line.seq)
    }

    private fun textLine(
        source: LineSource,
        text: String,
    ): TextLine = TextLine(seq = 1L, time = null, source = source, thread = null, text = text)

    private fun sampleEntry(
        source: LogSource,
        level: LogLevel?,
    ): LogEntry =
        LogEntry(
            seq = 7L,
            time = TIME,
            source = source,
            level = level,
            thread = "main",
            logger = null,
            message = "message",
            stackTrace = null,
        )
}
