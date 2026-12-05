package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.record.RECORD_FINISH_WAIT_MS
import com.mitsinsar.cdb.cli.record.RecordOutput
import com.mitsinsar.cdb.cli.record.RecordSettings
import com.mitsinsar.cdb.cli.record.solidPng
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.imageio.ImageIO

private const val REQUEST_MS = 10L
private const val FPS = 10
private const val LONG_TIMEOUT_MS = 600_000L
private const val BREAKING_REQUEST = 2

class McpRecorderTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var outputFolder: Path

    private val colours = listOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt())
    private val nowMs = AtomicLong()
    private val requestCount = AtomicInteger()
    private val released = CountDownLatch(1)
    private val paused = CountDownLatch(1)
    private val threads = mutableListOf<Thread>()
    private val gif by lazy { outputFolder.resolve("flow.gif") }
    private val settings by lazy { RecordSettings(RecordOutput.Gif(gif), window = null, FPS, LONG_TIMEOUT_MS) }

    @AfterEach
    fun releaseTheRecording() {
        released.countDown()
        threads.forEach(Thread::join)
    }

    @Test
    fun `starts and answers after the first frame`() {
        val start = recording(::changingFrame) { recorder -> recorder.start(null, settings) }

        assertEquals(RecordingStart.Started("Notes (pid 101)", settings), start)
        assertEquals(listOf("cdb-mcp-record"), threads.map(Thread::getName))
    }

    @Test
    fun `refuses a second start`() {
        val second =
            recording(::changingFrame) { recorder ->
                recorder.start(null, settings)
                recorder.start(null, settings)
            }

        assertEquals(RecordingStart.AlreadyRecording(gif), second)
    }

    @Test
    fun `stops and answers the summary`() {
        val stop =
            recording(::changingFrame) { recorder ->
                recorder.start(null, settings)
                released.countDown()
                recorder.stop()
            }

        val finished = stop as RecordingStop.Finished
        assertEquals(gif, finished.recorded.path)
        assertTrue(Files.isRegularFile(gif), "No file at $gif")
    }

    @Test
    fun `answers a recording that stopped by itself`() {
        released.countDown()
        val stop =
            recording(::changingFrame) { recorder ->
                recorder.start(null, settings.copy(timeoutMs = 1_000L))
                threads.forEach(Thread::join)
                recorder.stop()
            }

        assertEquals(
            "timeout",
            (stop as RecordingStop.Finished)
                .recorded.summary.stoppedBy.wireName,
        )
    }

    @Test
    fun `gives the next start the summary of a recording that stopped by itself`() {
        released.countDown()
        val start =
            recording(::changingFrame) { recorder ->
                recorder.start(null, settings.copy(timeoutMs = 1_000L))
                threads.forEach(Thread::join)
                recorder.start(null, settings)
            }

        val earlier = (start as RecordingStart.Started).earlier as RecordingStop.Finished
        assertEquals("timeout", earlier.recorded.summary.stoppedBy.wireName)
    }

    @Test
    fun `says nothing is recorded`() {
        val stop = recording(::changingFrame) { recorder -> recorder.stop() }

        assertEquals(RecordingStop.NothingRecorded, stop)
    }

    @Test
    fun `finishes the file when closed`() {
        val recorder = recorder(::changingFrame)
        recorder.start(null, settings)
        released.countDown()

        recorder.close()

        assertFalse(threads.single().isAlive, "The recording thread still runs")
        val reader = ImageIO.getImageReadersByFormatName("gif").next()
        reader.input = ImageIO.createImageInputStream(gif.toFile())
        assertTrue(reader.getNumImages(true) >= 1)
    }

    @Test
    fun `answers failed and keeps nothing running when the first frame fails`() {
        val start = recording(::windowMiss) { recorder -> recorder.start(null, settings) }

        assertTrue(start is RecordingStart.Refused, "Start: $start")
        assertFalse(threads.single().isAlive, "The recording thread still runs")
        assertFalse(Files.exists(gif))
    }

    @Test
    fun `answers failed when the stop times out`() {
        val recorder = recorder(::changingFrame, finishWaitMs = 0L)
        recorder.start(null, settings)
        // A stop that reaches the recording before its first pause finishes it at once, within any wait.
        paused.await()

        val stop = recorder.stop()

        val oneFrameMs = 1_000L / FPS
        assertEquals(RecordingStop.Failed(unfinishedFailure(oneFrameMs)), stop)
        assertFalse(Files.exists(gif))
    }

    @Test
    fun `records on a thread that cannot keep cdb running after a stop times out`() {
        recording(::changingFrame) { recorder -> recorder.start(null, settings) }

        assertTrue(threads.single().isDaemon, "The recording thread is not a daemon")
    }

    @Test
    fun `removes what it wrote when the recording breaks`() {
        released.countDown()
        val stop =
            recording(::frameThenBreak) { recorder ->
                recorder.start(null, settings)
                threads.forEach(Thread::join)
                recorder.stop()
            }

        assertEquals(
            RecordingStop.Failed(CommandFailure(ExitCode.CHECK_FAILED, McpRecordText.STOPPED_UNEXPECTEDLY)),
            stop,
        )
        assertEquals(emptyList<Path>(), Files.list(outputFolder).use { files -> files.toList() })
    }

    private fun unfinishedFailure(waitMs: Long): CommandFailure =
        CommandFailure(ExitCode.CHECK_FAILED, McpRecordText.unfinished(gif, waitMs))

    private fun <T> recording(
        answer: () -> ClientResult,
        use: (McpRecorder) -> T,
    ): T {
        val recorder = recorder(answer)
        try {
            return use(recorder)
        } finally {
            released.countDown()
            recorder.close()
        }
    }

    private fun recorder(
        answer: () -> ClientResult,
        finishWaitMs: Long = RECORD_FINISH_WAIT_MS,
    ): McpRecorder {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val runner =
            CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { _, _, _ ->
                requestCount.incrementAndGet()
                nowMs.addAndGet(REQUEST_MS)
                answer()
            }
        val newThread = { name: String, task: Runnable -> Thread(task, name).also(threads::add) }
        return McpRecorder(McpRecorderSetup(runner, nowMs::get, ::pause, newThread, finishWaitMs))
    }

    private fun pause(pauseMs: Long) {
        nowMs.addAndGet(pauseMs)
        paused.countDown()
        released.await()
    }

    private fun changingFrame(): ClientResult {
        val png = solidPng(20, 10, colours[requestCount.get() % colours.size])
        val method = CaptureMethod.SKIKO_SNAPSHOT
        val screenshot = CommandResult.ScreenshotResult(Base64.getEncoder().encodeToString(png), 20, 10, 2.0, method)
        return ClientResult.Answered(Response.Outcome.Success(screenshot))
    }

    private fun frameThenBreak(): ClientResult {
        if (requestCount.get() > BREAKING_REQUEST) error("the recording broke")
        return changingFrame()
    }

    private fun windowMiss(): ClientResult =
        ClientResult.Answered(
            Response.Outcome.Failure(AgentError.NotFound(emptyList(), subject = MissingSubject.WINDOW)),
        )
}
