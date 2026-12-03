package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.LogSource
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.io.PrintStream
import java.lang.ref.WeakReference
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

class StreamTeeTest {
    private val recorded = mutableListOf<CapturedLine>()
    private val neverSkip = LineFilter { false }

    @Test
    fun `forwards every byte unchanged`() {
        assertArrayEquals(plainBytes("héllo ✓", StandardCharsets.UTF_8), teedBytes("héllo ✓", StandardCharsets.UTF_8))
        assertArrayEquals(plainBytes("é", StandardCharsets.ISO_8859_1), teedBytes("é", StandardCharsets.ISO_8859_1))
    }

    @Test
    fun `records each line with its source`() {
        val tee =
            StreamTee(originalOver(ByteArrayOutputStream()), LineRecording(LogSource.STDERR, recorded::add, neverSkip))

        tee.stream.println("first")
        tee.stream.println("second")

        assertEquals(listOf("first", "second"), recorded.map { line -> line.message })
        assertEquals(setOf(LogSource.STDERR), recorded.map { line -> line.source }.toSet())
        assertEquals(Thread.currentThread().name, recorded.first().thread)
    }

    @Test
    fun `keeps forwarding when recording fails`() {
        val bytes = ByteArrayOutputStream()
        val failingSink: (CapturedLine) -> Unit = { error("recording broke") }
        val tee = StreamTee(originalOver(bytes), LineRecording(LogSource.STDOUT, failingSink, neverSkip))

        tee.stream.println("still here")

        assertEquals("still here${System.lineSeparator()}", bytes.toString(StandardCharsets.UTF_8))
    }

    @Test
    fun `keeps forwarding when recording overflows the stack`() {
        val bytes = ByteArrayOutputStream()
        val overflowingSink: (CapturedLine) -> Unit = { throw StackOverflowError() }
        val tee = StreamTee(originalOver(bytes), LineRecording(LogSource.STDOUT, overflowingSink, neverSkip))

        tee.stream.println("still here")

        assertEquals("still here${System.lineSeparator()}", bytes.toString(StandardCharsets.UTF_8))
    }

    @Test
    fun `skips a line the filter skips`() {
        val tee =
            StreamTee(originalOver(ByteArrayOutputStream()), LineRecording(LogSource.STDOUT, recorded::add) { true })

        tee.stream.println("skipped")

        assertEquals(emptyList<CapturedLine>(), recorded)
    }

    @Test
    fun `records nothing after it stops recording`() {
        val bytes = ByteArrayOutputStream()
        val tee = StreamTee(originalOver(bytes), recordingStdout())

        tee.stopRecording()
        tee.stream.println("forwarded only")

        assertEquals(emptyList<CapturedLine>(), recorded)
        assertEquals("forwarded only${System.lineSeparator()}", bytes.toString(StandardCharsets.UTF_8))
    }

    @Test
    fun `lets go of its sink when it stops recording`() {
        val (tee, sinkReference) = teeWithWeaklyHeldSink()

        tee.stopRecording()

        assertTrue(isCollected(sinkReference))
        tee.stream.println("still forwarded")
    }

    @Test
    fun `closes the original when the host closes it`() {
        val bytes = CloseTrackingStream()
        val tee = StreamTee(originalOver(bytes), recordingStdout())

        tee.stream.close()

        assertTrue(bytes.isClosed)
    }

    @Test
    fun `reports an error of the original`() {
        val tee = StreamTee(PrintStream(FailingStream(), true, StandardCharsets.UTF_8), recordingStdout())

        tee.stream.println("lost")

        assertTrue(tee.stream.checkError())
    }

    @Test
    fun `reports no error while the original has none`() {
        val tee = StreamTee(originalOver(ByteArrayOutputStream()), recordingStdout())

        tee.stream.println("kept")

        assertFalse(tee.stream.checkError())
    }

    private fun teeWithWeaklyHeldSink(): Pair<StreamTee, WeakReference<HeldSink>> {
        val sink = HeldSink()
        val tee =
            StreamTee(originalOver(ByteArrayOutputStream()), LineRecording(LogSource.STDOUT, sink::add, neverSkip))
        return tee to WeakReference(sink)
    }

    private fun teedBytes(
        text: String,
        charset: Charset,
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        val tee = StreamTee(PrintStream(bytes, true, charset), recordingStdout())
        tee.stream.println(text)
        return bytes.toByteArray()
    }

    private fun plainBytes(
        text: String,
        charset: Charset,
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        PrintStream(bytes, true, charset).println(text)
        return bytes.toByteArray()
    }

    private fun recordingStdout(): LineRecording = LineRecording(LogSource.STDOUT, recorded::add, neverSkip)

    private fun originalOver(bytes: ByteArrayOutputStream): PrintStream =
        PrintStream(bytes, true, StandardCharsets.UTF_8)

    private class FailingStream : OutputStream() {
        override fun write(byte: Int): Unit = throw IOException("pipe closed")
    }

    private class CloseTrackingStream : ByteArrayOutputStream() {
        var isClosed = false
            private set

        override fun close() {
            isClosed = true
        }
    }
}
