package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.ExitCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

private const val PID = 4812L

class LaunchLogReaderTest {
    @TempDir
    lateinit var folder: Path

    private val log: Path by lazy { folder.resolve("launch-1.log") }
    private var isAppAlive = true

    @Test
    fun `reads the lines of a log`() {
        Files.writeString(log, "cdb-sample: ready\nWARN slow\n")

        val read = reader().readNew() as LogRead.Lines

        assertEquals(listOf("cdb-sample: ready", "WARN slow"), read.lines.map(LogLine::message))
        assertEquals(listOf(1L, 2L), read.lines.map(LogLine::seq))
        assertTrue(read.lines.all { line -> line.source == LineSource.LOG && line.time == null })
    }

    @Test
    fun `reads only what was appended since the last read`() {
        Files.writeString(log, "first\n")
        val reader = reader()
        reader.readNew()

        append("second\n")
        val read = reader.readNew() as LogRead.Lines

        assertEquals(listOf("second"), read.lines.map(LogLine::message))
        assertEquals(listOf(2L), read.lines.map(LogLine::seq))
    }

    @Test
    fun `keeps a partial line until its newline`() {
        Files.writeString(log, "first\nsec")
        val reader = reader()
        val firstRead = reader.readNew() as LogRead.Lines

        append("ond\n")
        val secondRead = reader.readNew() as LogRead.Lines

        assertEquals(listOf("first"), firstRead.lines.map(LogLine::message))
        assertEquals(listOf("second"), secondRead.lines.map(LogLine::message))
    }

    @Test
    fun `ends with the partial line when the app is gone`() {
        Files.writeString(log, "first\nlast words")
        isAppAlive = false

        val read = reader().readNew() as LogRead.Ended

        assertEquals(listOf("first", "last words"), read.lines.map(LogLine::message))
        assertEquals(listOf(LogcatNoteText.exited("SampleAppKt (pid $PID)")), read.notes)
    }

    @Test
    fun `notes that the app is not running`() {
        Files.writeString(log, "first\n")
        isAppAlive = false

        val read = reader(isRunning = false).readNew() as LogRead.Ended

        assertEquals(listOf(LogcatNoteText.notRunning("SampleAppKt", "launch-1", log.toString())), read.notes)
    }

    @Test
    fun `ends a launch that is not running even when its pid is in use again`() {
        Files.writeString(log, "first\n")

        val read = reader(isRunning = false).readNew()

        assertTrue(read is LogRead.Ended, "Read: $read")
    }

    @Test
    fun `replaces invalid bytes`() {
        Files.write(log, byteArrayOf('o'.code.toByte(), 0xFF.toByte(), 'k'.code.toByte(), '\n'.code.toByte()))

        val read = reader().readNew() as LogRead.Lines

        assertEquals(listOf("o�k"), read.lines.map(LogLine::message))
    }

    @Test
    fun `fails naming the file when it cannot be read`() {
        val read = reader().readNew() as LogRead.Failed

        assertEquals(ExitCode.NO_APP, read.failure.exitCode)
        assertTrue(read.failure.message.startsWith("Could not read the launch log $log of SampleAppKt: "))
    }

    private fun reader(isRunning: Boolean = true): LaunchLogReader =
        LaunchLogReader(LogSourceChoice.LaunchLog(log, "SampleAppKt", PID, isRunning, "launch-1")) { isAppAlive }

    private fun append(text: String) {
        Files.writeString(log, text, StandardOpenOption.APPEND)
    }
}
