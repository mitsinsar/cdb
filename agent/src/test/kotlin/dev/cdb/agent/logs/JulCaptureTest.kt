package dev.cdb.agent.logs

import dev.cdb.protocol.response.LogLevel
import dev.cdb.protocol.response.LogSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.ref.WeakReference
import java.util.logging.Handler
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger

class JulCaptureTest {
    private val recorded = mutableListOf<CapturedLine>()
    private val capture = JulCapture(recorded::add)

    @Test
    fun `records a record with its level logger and message`() {
        capture.publish(recordOf(Level.WARNING, "hello"))

        val line = recorded.single()
        assertEquals(
            listOf(LogSource.JUL, LogLevel.WARN, "echo", "hello", Thread.currentThread().name),
            listOf(line.source, line.level, line.logger, line.message, line.thread),
        )
    }

    @Test
    fun `applies the record's parameters`() {
        val logger = privateLogger()
        logger.addHandler(capture)

        logger.log(Level.WARNING, "answer={0}", 42)

        assertEquals("answer=42", recorded.single().message)
    }

    @Test
    fun `records the thrown stack trace`() {
        val record = recordOf(Level.SEVERE, "failed").apply { thrown = IllegalStateException("boom") }

        capture.publish(record)

        assertTrue(
            recorded
                .single()
                .stackTrace
                .orEmpty()
                .contains("IllegalStateException: boom"),
        )
    }

    @Test
    fun `records a stand-in when the message cannot be formatted`() {
        val record = recordOf(Level.INFO, "{0}").apply { parameters = arrayOf(UnprintableValue()) }

        capture.publish(record)

        assertEquals("cdb could not record a log record: java.lang.AssertionError", recorded.single().message)
    }

    @Test
    fun `caps a long message`() {
        capture.publish(recordOf(Level.INFO, "x".repeat(LOG_MESSAGE_MAX_CHARS * 2)))

        assertEquals(LOG_MESSAGE_MAX_CHARS, recorded.single().message.length)
    }

    @Test
    fun `records nothing after it stops recording`() {
        capture.stopRecording()

        capture.publish(recordOf(Level.WARNING, "ignored"))

        assertEquals(emptyList<CapturedLine>(), recorded)
    }

    @Test
    fun `lets go of its sink when it stops recording`() {
        val (heldCapture, sinkReference) = captureWithWeaklyHeldSink()

        heldCapture.stopRecording()

        assertTrue(isCollected(sinkReference))
        heldCapture.publish(recordOf(Level.WARNING, "after stopping"))
    }

    @Test
    fun `sees a line written from a handler as written by logging`() {
        val checksInsideLogging = mutableListOf<Boolean>()
        val logger = privateLogger()
        logger.addHandler(CheckingHandler(checksInsideLogging))

        logger.warning("checked")

        assertEquals(listOf(true), checksInsideLogging)
        assertFalse(JulWriterCheck.isSkipped())
    }

    private fun captureWithWeaklyHeldSink(): Pair<JulCapture, WeakReference<HeldSink>> {
        val sink = HeldSink()
        return JulCapture(sink::add) to WeakReference(sink)
    }

    private fun recordOf(
        level: Level,
        message: String,
    ): LogRecord = LogRecord(level, message).apply { loggerName = "echo" }

    private fun privateLogger(): Logger = Logger.getAnonymousLogger().apply { useParentHandlers = false }

    // The JDK's own formatMessage falls back to the raw text on an Exception, so only an Error reaches the capture.
    private class UnprintableValue : Number() {
        override fun toByte(): Byte = unprintable()

        override fun toShort(): Short = unprintable()

        override fun toInt(): Int = unprintable()

        override fun toLong(): Long = unprintable()

        override fun toFloat(): Float = unprintable()

        override fun toDouble(): Double = unprintable()

        private fun unprintable(): Nothing = throw AssertionError("unprintable")
    }

    private class CheckingHandler(
        private val checks: MutableList<Boolean>,
    ) : Handler() {
        override fun publish(record: LogRecord?) {
            checks.add(JulWriterCheck.isSkipped())
        }

        override fun flush() = Unit

        override fun close() = Unit
    }
}
