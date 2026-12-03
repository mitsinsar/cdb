package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.response.LogLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId

private val UTC: ZoneId = ZoneId.of("UTC")
private val TIME: Instant = Instant.parse("2026-12-01T09:42:03.120Z")

class LogPrinterTest {
    private val ready = sampleLine("cdb-sample: ready").copy(seq = 12L, time = TIME, thread = "main")

    @Test
    fun `prints time letter and message`() {
        assertEquals("09:42:03.120 I cdb-sample: ready", LogPrinter.text(ready, UTC))
    }

    @Test
    fun `prints every level letter`() {
        val letters = LogLevel.entries.map { level -> LogPrinter.text(ready.copy(level = level), UTC)[13] }

        assertEquals(listOf('T', 'D', 'I', 'W', 'E', '?'), letters)
    }

    @Test
    fun `prints a logging line with its logger`() {
        val logged =
            ready
                .copy(level = LogLevel.WARN, source = LineSource.JUL, logger = "com.example.Repository")
                .copy(message = "cache miss for 42")

        assertEquals("09:42:03.120 W com.example.Repository: cache miss for 42", LogPrinter.text(logged, UTC))
    }

    @Test
    fun `prints a launch log line without time`() {
        val logLine = sampleLine("cdb-sample: ready", source = LineSource.LOG)

        assertEquals("I cdb-sample: ready", LogPrinter.text(logLine, UTC))
    }

    @Test
    fun `prints a continuation as it came`() {
        val frame = sampleLine("\tat com.example.Main", LogLevel.ERROR).copy(time = TIME).continuing()

        assertEquals("\tat com.example.Main", LogPrinter.text(frame, UTC))
    }

    @Test
    fun `prints a stack trace under its line`() {
        val thrown =
            ready
                .copy(level = LogLevel.ERROR, source = LineSource.UNCAUGHT, isUncaught = true)
                .copy(message = "Exception in thread \"main\" boom", stackTrace = "java.lang.Error: boom\n\tat Main")

        val expected = "09:42:03.120 E Exception in thread \"main\" boom\njava.lang.Error: boom\n\tat Main"
        assertEquals(expected, LogPrinter.text(thrown, UTC))
    }

    @Test
    fun `writes every json field`() {
        val expected =
            """{"seq":12,"time":"2026-12-01T09:42:03.120Z","level":"info","source":"stdout","thread":"main",""" +
                """"logger":null,"message":"cdb-sample: ready","stackTrace":null,"uncaught":false}"""

        assertEquals(expected, LogPrinter.json(ready).toJsonText())
    }

    @Test
    fun `writes null time and thread for a launch log line`() {
        val logLine = sampleLine("cdb-sample: ready", source = LineSource.LOG).copy(seq = 3L)

        val expected =
            """{"seq":3,"time":null,"level":"info","source":"log","thread":null,"logger":null,""" +
                """"message":"cdb-sample: ready","stackTrace":null,"uncaught":false}"""
        assertEquals(expected, LogPrinter.json(logLine).toJsonText())
    }
}
