package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.LogLevel
import com.mitsinsar.cdb.protocol.response.LogSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.lang.ref.WeakReference
import java.nio.charset.StandardCharsets

class UncaughtCaptureTest {
    private val recorded = mutableListOf<CapturedLine>()
    private val handled = mutableListOf<Pair<Thread, Throwable>>()
    private val previous = Thread.UncaughtExceptionHandler { thread, error -> handled.add(thread to error) }
    private val printed = ByteArrayOutputStream()
    private val thread = Thread("t")
    private val error = IllegalStateException("boom")

    @Test
    fun `records the exception with its thread and stack trace`() {
        val capture = UncaughtCapture(previous, recorded::add, ::printStream)

        capture.uncaughtException(thread, error)

        val line = recorded.single()
        assertEquals(
            listOf(
                LogSource.UNCAUGHT,
                LogLevel.ERROR,
                "t",
                "Exception in thread \"t\" java.lang.IllegalStateException: boom",
            ),
            listOf(line.source, line.level, line.thread, line.message),
        )
        assertTrue(line.stackTrace.orEmpty().contains("IllegalStateException: boom"))
    }

    @Test
    fun `caps a long message`() {
        val capture = UncaughtCapture(previous, recorded::add, ::printStream)

        capture.uncaughtException(thread, IllegalStateException("x".repeat(LOG_MESSAGE_MAX_CHARS * 2)))

        assertEquals(LOG_MESSAGE_MAX_CHARS, recorded.single().message.length)
    }

    @Test
    fun `calls the previous handler`() {
        val capture = UncaughtCapture(previous, recorded::add, ::printStream)

        capture.uncaughtException(thread, error)

        assertEquals(listOf(thread to error), handled)
    }

    @Test
    fun `prints what the JDK prints when there is no previous handler`() {
        val capture = UncaughtCapture(null, recorded::add, ::printStream)

        capture.uncaughtException(thread, error)

        assertEquals(jdkText(), printed.toString(StandardCharsets.UTF_8))
    }

    @Test
    fun `calls the previous handler when recording runs out of memory`() {
        val capture = UncaughtCapture(previous, ::runOutOfMemory, ::printStream)

        assertThrows(OutOfMemoryError::class.java) { capture.uncaughtException(thread, error) }

        assertEquals(listOf(thread to error), handled)
    }

    @Test
    fun `prints what the JDK prints when recording runs out of memory and there is no previous handler`() {
        val capture = UncaughtCapture(null, ::runOutOfMemory, ::printStream)

        assertThrows(OutOfMemoryError::class.java) { capture.uncaughtException(thread, error) }

        assertEquals(jdkText(), printed.toString(StandardCharsets.UTF_8))
    }

    @Test
    fun `marks its own printing so the tee skips it`() {
        val checksWhilePassingOn = mutableListOf<Boolean>()
        val checkingPrevious =
            Thread.UncaughtExceptionHandler {
                _,
                _,
                ->
                checksWhilePassingOn.add(UncaughtPrinting.isSkipped())
            }
        val capture = UncaughtCapture(checkingPrevious, recorded::add, ::printStream)

        capture.uncaughtException(thread, error)

        assertEquals(listOf(true), checksWhilePassingOn)
        assertFalse(UncaughtPrinting.isSkipped())
    }

    @Test
    fun `keeps calling the previous handler after it stops recording`() {
        val capture = UncaughtCapture(previous, recorded::add, ::printStream)

        capture.stopRecording()
        capture.uncaughtException(thread, error)

        assertEquals(emptyList<CapturedLine>(), recorded)
        assertEquals(listOf(thread to error), handled)
    }

    @Test
    fun `lets go of its sink when it stops recording`() {
        val (capture, sinkReference) = captureWithWeaklyHeldSink()

        capture.stopRecording()

        assertTrue(isCollected(sinkReference))
        capture.uncaughtException(thread, error)
        assertEquals(listOf(thread to error), handled)
    }

    private fun captureWithWeaklyHeldSink(): Pair<UncaughtCapture, WeakReference<HeldSink>> {
        val sink = HeldSink()
        return UncaughtCapture(previous, sink::add, ::printStream) to WeakReference(sink)
    }

    private fun runOutOfMemory(line: CapturedLine): Unit = throw OutOfMemoryError("recording ${line.thread}")

    private fun printStream(): PrintStream = PrintStream(printed, true, StandardCharsets.UTF_8)

    private fun jdkText(): String {
        val expected = ByteArrayOutputStream()
        val stream = PrintStream(expected, true, StandardCharsets.UTF_8)
        stream.print("Exception in thread \"t\" ")
        error.printStackTrace(stream)
        return expected.toString(StandardCharsets.UTF_8)
    }
}
