package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64

private const val REQUEST_MS = 10L
private const val FPS = 10

class RecordingRunTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var outputFolder: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val colours = listOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt())
    private val stop = StopSignal()
    private val started = mutableListOf<PortFile>()
    private var nowMs = 0L
    private var requestCount = 0

    @Test
    fun `records until stopped`() {
        val result = record { changingFrame().also { stopAfterThirdFrame() } }

        val recorded = (result as RecordingResult.Recorded).recorded
        assertEquals(listOf(3, StopReason.SIGNAL), listOf(recorded.summary.frames, recorded.summary.stoppedBy))
        assertTrue(Files.isRegularFile(recorded.path), "No file at ${recorded.path}")
    }

    @Test
    fun `reports a failed first frame`() {
        val result = record { windowMiss() }

        assertEquals(ExitCode.CHECK_FAILED, (result as RecordingResult.Failed).failure.exitCode)
    }

    @Test
    fun `notes a window that closed`() {
        val result = record { if (requestCount <= 3) changingFrame() else windowMiss() }

        val expected = "The first showing window of Notes closed after 0.3s; the recording stops there."
        assertEquals(listOf(expected), (result as RecordingResult.Recorded).notes)
    }

    @Test
    fun `calls the started notice once`() {
        record { changingFrame() }

        assertEquals(listOf(notes), started)
    }

    private fun stopAfterThirdFrame() {
        if (requestCount == 3) stop.request()
    }

    private fun record(answer: () -> ClientResult): RecordingResult {
        writePortFile(home, notes)
        val runner =
            CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { _, _, _ ->
                requestCount += 1
                nowMs += REQUEST_MS
                answer()
            }
        val gif = outputFolder.resolve("demo.gif")
        val settings = RecordSettings(RecordOutput.Gif(gif), window = null, fps = FPS, timeoutMs = 1_000L)
        val tools = RecordingTools(runner, { nowMs }, { pauseMs -> nowMs += pauseMs })
        val request = RecordingRequest(tools, app = null, settings, GifSink(gif))
        return runRecording(request, stop, RecordingNotices(started = { app -> started.add(app) }, screenCaptured = {}))
    }

    private fun changingFrame(): ClientResult {
        val png = solidPng(20, 10, colours[requestCount % colours.size])
        val method = CaptureMethod.SKIKO_SNAPSHOT
        val screenshot = CommandResult.ScreenshotResult(Base64.getEncoder().encodeToString(png), 20, 10, 2.0, method)
        return ClientResult.Answered(Response.Outcome.Success(screenshot))
    }

    private fun windowMiss(): ClientResult =
        ClientResult.Answered(
            Response.Outcome.Failure(AgentError.NotFound(emptyList(), subject = MissingSubject.WINDOW)),
        )
}
