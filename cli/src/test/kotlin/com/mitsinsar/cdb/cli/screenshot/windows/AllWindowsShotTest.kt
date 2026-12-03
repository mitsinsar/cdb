package com.mitsinsar.cdb.cli.screenshot.windows

import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.screenshot.ShotReport
import com.mitsinsar.cdb.cli.screenshot.pngBytesOf
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.request.COMMAND_WINDOWS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import com.mitsinsar.cdb.protocol.window.WindowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64

class AllWindowsShotTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var outputFolder: Path

    private val app = samplePortFile(pid = 101, name = "Notes")
    private val main = windowAt(0, "Main")
    private val dialog = windowAt(1, "Dialog")
    private val output by lazy { outputFolder.resolve("all.png") }
    private val capturedIndexes = mutableListOf<Int>()
    private var closedIndex: Int? = null
    private var brokenIndex: Int? = null

    @Test
    fun `saves one file per window in order`() {
        val outcome = shoot(listOf(main, dialog))

        val shots = (outcome as AllWindowsOutcome.Saved).shots
        val expected = listOf(outputFolder.resolve("all-0.png"), outputFolder.resolve("all-1.png"))
        assertEquals(expected, shots.map { shot -> shot.path })
        assertTrue(expected.all(Files::exists))
    }

    @Test
    fun `skips a minimised window with a note`() {
        val outcome = shoot(listOf(main, dialog.copy(states = listOf(WindowState.MINIMISED))))

        val saved = outcome as AllWindowsOutcome.Saved
        assertEquals(listOf(0), saved.shots.map { shot -> shot.window.index })
        assertEquals(listOf("Skipped window 1 \"Dialog\": it is minimised."), saved.notes)
    }

    @Test
    fun `skips a window that closed with a note`() {
        closedIndex = 1

        val outcome = shoot(listOf(main, dialog))

        val saved = outcome as AllWindowsOutcome.Saved
        assertEquals(listOf(0), saved.shots.map { shot -> shot.window.index })
        assertEquals(listOf("Skipped window 1 \"Dialog\": it closed before its picture was taken."), saved.notes)
    }

    @Test
    fun `exits one when nothing was captured`() {
        val outcome = shoot(listOf(main.copy(states = listOf(WindowState.MINIMISED))))

        val failure = (outcome as AllWindowsOutcome.Failed).failure
        assertEquals(ExitCode.CHECK_FAILED, failure.exitCode)
        assertEquals("No window of Notes (pid 101) could be captured.", failure.message)
    }

    @Test
    fun `exits three when the agent cannot list windows`() {
        val outcome = shoot(listOf(main), commands = SLICE_ONE_COMMANDS)

        assertEquals(ExitCode.NO_APP, (outcome as AllWindowsOutcome.Failed).failure.exitCode)
    }

    @Test
    fun `prints every window as json`() {
        val report = allWindowsReport(shoot(listOf(main, dialog))) as ShotReport.Printed

        val windows = (report.json as JsonObject).fields["windows"] as JsonArray
        val first = windows.items.first() as JsonObject
        assertEquals(JsonString("Main"), first.fields["title"])
        assertEquals(JsonString(outputFolder.resolve("all-0.png").toString()), first.fields["path"])
        assertEquals(2, windows.items.size)
    }

    @Test
    fun `stops capturing at the first window the agent fails on`() {
        brokenIndex = 0

        val outcome = shoot(listOf(main, dialog))

        assertEquals(ExitCode.AGENT_ERROR, (outcome as AllWindowsOutcome.Failed).failure.exitCode)
        assertEquals(listOf(0), capturedIndexes)
    }

    @Test
    fun `names the files already written when a later one cannot be written`() {
        Files.createDirectory(outputFolder.resolve("all-1.png"))

        val outcome = shoot(listOf(main, dialog))

        val failure = (outcome as AllWindowsOutcome.Failed).failure
        val written = "\nAlready written: ${outputFolder.resolve("all-0.png")}."
        assertTrue(failure.message.endsWith(written), failure.message)
    }

    private fun shoot(
        windows: List<WindowInfo>,
        commands: List<String> = SLICE_ONE_COMMANDS + COMMAND_WINDOWS,
    ): AllWindowsOutcome {
        writePortFile(home, app)
        val info = CommandResult.InfoResult("0.11.0", windowCount = windows.size, commands = commands)
        val runner =
            CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { _, command, _ ->
                when (command) {
                    Command.Info -> answered(info)
                    Command.ListWindows -> answered(CommandResult.WindowList(windows))
                    else -> screenshotAnswer(command as Command.Screenshot)
                }
            }
        return takeAllWindowShots(null, output, runner)
    }

    private fun screenshotAnswer(command: Command.Screenshot): ClientResult {
        val index = (command.window as WindowSelector.ByIndex).index
        capturedIndexes += index
        if (index == closedIndex) return failed(AgentError.NotFound(emptyList(), MissingSubject.WINDOW))
        if (index == brokenIndex) return failed(AgentError.Internal("the capture broke"))
        val png = Base64.getEncoder().encodeToString(pngBytesOf(BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB)))
        return answered(CommandResult.ScreenshotResult(png, 2, 2, 1.0, CaptureMethod.SKIKO_SNAPSHOT))
    }

    private fun windowAt(
        index: Int,
        title: String,
    ): WindowInfo = WindowInfo(index, title, WindowKind.FRAME, Bounds(0.0, 0.0, 2.0, 2.0), 1.0, emptyList(), null)

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))

    private fun failed(error: AgentError) = ClientResult.Answered(Response.Outcome.Failure(error))
}
