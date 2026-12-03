package com.mitsinsar.cdb.cli.record

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64
import javax.imageio.ImageIO

private const val REQUEST_MS = 10L

class RecordCommandTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var outputFolder: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val colours = listOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt())
    private var nowMs = 0L
    private var requestCount = 0
    private var hookAction: (() -> Unit)? = null
    private var finishWaitMs = RECORD_FINISH_WAIT_MS

    @Test
    fun `records a gif until the timeout`() {
        writePortFile(home, notes)
        val gif = outputFolder.resolve("demo.gif")

        val result = run(listOf("record", "-o", gif.toString(), "--timeout", "1s")) { changingFrame() }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("$gif: 10 frames over 1s (10 a second).\n", result.stdout)
        val reader = ImageIO.getImageReadersByFormatName("gif").next()
        reader.input = ImageIO.createImageInputStream(gif.toFile())
        assertEquals(10, reader.getNumImages(true))
    }

    @Test
    fun `records frames into a folder`() {
        writePortFile(home, notes)
        val frames = outputFolder.resolve("frames")

        val result =
            run(listOf("record", "--frames", frames.toString(), "--timeout", "300ms", "--json")) { changingFrame() }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertTrue(result.stdout.contains("\"format\":\"frames\""), "Stdout: ${result.stdout}")
        assertEquals(
            listOf("frame-00001.png", "frame-00002.png", "frame-00003.png"),
            Files.list(frames).use { names ->
                names.map { path -> path.fileName.toString() }.sorted().toList()
            },
        )
    }

    @Test
    fun `finishes the file when stopped by a signal`() {
        writePortFile(home, notes)
        val gif = outputFolder.resolve("demo.gif")
        var hookThread: Thread? = null

        val result =
            run(listOf("record", "-o", gif.toString(), "--json")) {
                if (requestCount == 2) hookThread = startedHook()
                changingFrame()
            }

        hookThread?.join()
        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertTrue(result.stdout.contains("\"stoppedBy\":\"signal\""), "Stdout: ${result.stdout}")
        val reader = ImageIO.getImageReadersByFormatName("gif").next()
        reader.input = ImageIO.createImageInputStream(gif.toFile())
        assertEquals(2, reader.getNumImages(true))
    }

    @Test
    fun `leaves no temporary file when the gif is not finished before shutdown`() {
        writePortFile(home, notes)
        val gif = outputFolder.resolve("demo.gif")
        finishWaitMs = 0
        var leftAtShutdown: List<Path>? = null

        run(listOf("record", "-o", gif.toString())) {
            if (requestCount == 3) leftAtShutdown = filesAfterShutdownHook()
            changingFrame()
        }

        assertEquals(emptyList<Path>(), leftAtShutdown)
    }

    @Test
    fun `fails when the window is missing at the start`() {
        writePortFile(home, notes)
        val gif = outputFolder.resolve("demo.gif")

        val result = run(listOf("record", "-o", gif.toString())) { windowMiss() }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertFalse(Files.exists(gif))
        assertEquals(emptyList<Path>(), Files.list(outputFolder).use { paths -> paths.toList() })
    }

    @Test
    fun `notes a window that closed`() {
        writePortFile(home, notes)
        val gif = outputFolder.resolve("demo.gif")

        val result =
            run(listOf("record", "-o", gif.toString())) {
                if (requestCount <=
                    3
                ) {
                    changingFrame()
                } else {
                    windowMiss()
                }
            }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("The first showing window of Notes closed after 0.3s; the recording stops there.\n", result.stderr)
    }

    @Test
    fun `notes screenshots that failed mid-recording`() {
        writePortFile(home, notes)
        val gif = outputFolder.resolve("demo.gif")

        val result =
            run(listOf("record", "-o", gif.toString(), "--timeout", "1s", "--json")) {
                if (requestCount == 2) internalError() else changingFrame()
            }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertTrue(result.stdout.contains("\"failedFrames\":1"), "Stdout: ${result.stdout}")
        val expected =
            "1 screenshot failed during the recording; the frame before each one is shown longer. First failure: "
        assertTrue(result.stderr.startsWith(expected), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits one when every screenshot after the first failed`() {
        writePortFile(home, notes)
        val gif = outputFolder.resolve("demo.gif")

        val result =
            run(listOf("record", "-o", gif.toString(), "--timeout", "1s")) {
                if (requestCount == 1) changingFrame() else internalError()
            }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val expected = "Every screenshot after the first failed (9 screenshots), so $gif holds only the first frame. "
        assertTrue(result.stderr.startsWith(expected), "Stderr: ${result.stderr}")
        assertTrue(Files.exists(gif))
    }

    private fun internalError(): ClientResult =
        ClientResult.Answered(Response.Outcome.Failure(AgentError.Internal("Capture failed")))

    @Test
    fun `warns once when frames are captured from the screen`() {
        writePortFile(home, notes)
        val gif = outputFolder.resolve("demo.gif")

        val result =
            run(listOf("record", "-o", gif.toString(), "--timeout", "1s")) {
                changingFrame(CaptureMethod.SCREEN_CAPTURE)
            }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals(ScreenshotText.SCREEN_CAPTURED + "\n", result.stderr)
    }

    private fun startedHook(): Thread {
        val action = checkNotNull(hookAction)
        val thread = Thread(action)
        thread.start()
        while (thread.state != Thread.State.TIMED_WAITING) Thread.onSpinWait()
        return thread
    }

    private fun filesAfterShutdownHook(): List<Path> {
        val thread = Thread(checkNotNull(hookAction))
        thread.start()
        thread.join()
        return Files.list(outputFolder).use { paths -> paths.toList() }
    }

    private fun changingFrame(method: CaptureMethod = CaptureMethod.SKIKO_SNAPSHOT): ClientResult {
        val png = solidPng(20, 10, colours[requestCount % colours.size])
        val screenshot = CommandResult.ScreenshotResult(Base64.getEncoder().encodeToString(png), 20, 10, 2.0, method)
        return ClientResult.Answered(Response.Outcome.Success(screenshot))
    }

    private fun windowMiss(): ClientResult =
        ClientResult.Answered(
            Response.Outcome.Failure(AgentError.NotFound(emptyList(), subject = MissingSubject.WINDOW)),
        )

    private fun run(
        arguments: List<String>,
        answer: () -> ClientResult,
    ): CliktCommandTestResult {
        val runner =
            CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { _, _, _ ->
                requestCount += 1
                nowMs += REQUEST_MS
                answer()
            }
        val setup =
            RecordSetup(
                runner = runner,
                clock = { nowMs },
                pause = { pauseMs -> nowMs += pauseMs },
                isTerminal = false,
                onShutdown = { action -> AutoCloseable { }.also { hookAction = action } },
                finishWaitMs = finishWaitMs,
            )
        val command = CdbCommand().subcommands(RecordCommand(setup))
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }
}
