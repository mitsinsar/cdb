package com.mitsinsar.cdb.cli.inspect

import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.screenshot.markedScreenshotOf
import com.mitsinsar.cdb.cli.screenshot.sampleElement
import com.mitsinsar.cdb.cli.screenshot.sampleWindow
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.cli.window.MAIN_WINDOW
import com.mitsinsar.cdb.cli.window.SAVE_DIALOG
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.discovery.DiscoveryText
import com.mitsinsar.cdb.client.discovery.SweptApps
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.inspector.Capture
import com.mitsinsar.cdb.inspector.WindowListing
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class RunnerSnapshotSourceTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val screenshot = markedScreenshotOf(sampleWindow(listOf(sampleElement("Save"))))

    @Test
    fun `asks for a screenshot with its tree`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        sourceAnswering { command ->
            sent.add(command)
            answered(screenshot)
        }.capture(WindowSelector.ByIndex(1))

        assertEquals(listOf(Command.Screenshot(WindowSelector.ByIndex(1), withTree = true)), sent)
    }

    @Test
    fun `answers taken with the app label`() {
        writePortFile(home, notes)

        val capture = sourceAnswering { answered(screenshot) }.capture(null)

        assertEquals(Capture.Taken("Notes (pid 101)", screenshot, emptyList()), capture)
    }

    @Test
    fun `adds the partial tree note`() {
        writePortFile(home, notes)
        val partial = screenshot.copy(isTreeComplete = false)

        val capture = sourceAnswering { answered(partial) }.capture(null)

        assertEquals(listOf(InspectText.PARTIAL_TREE), (capture as Capture.Taken).notes)
    }

    @Test
    fun `adds the screen capture note`() {
        writePortFile(home, notes)
        val captured = screenshot.copy(method = CaptureMethod.SCREEN_CAPTURE)

        val capture = sourceAnswering { answered(captured) }.capture(null)

        assertEquals(listOf(ScreenshotText.SCREEN_CAPTURED), (capture as Capture.Taken).notes)
    }

    @Test
    fun `answers no window when the agent finds no window`() {
        writePortFile(home, notes)
        val send = answeringInfo(inspectableInfo) { refused(noWindowRefusal) }

        val capture = RunnerSnapshotSource(runnerAnswering(home, send), "Notes").capture(null)

        val refusal = runnerAnswering(home, send).run("Notes", Command.Screenshot(null, withTree = true))
        assertEquals(Capture.NoWindow((refusal as RunOutcome.Failed).failure.message), capture)
    }

    @Test
    fun `answers failed with the cli's text when no app is running`() {
        val capture = sourceAnswering { answered(screenshot) }.capture(null)

        assertEquals(Capture.Failed(DiscoveryText.noAppRunning(home)), capture)
    }

    @Test
    fun `does not diagnose when no app is running`() {
        val diagnosed = mutableListOf<SweptApps>()
        val recordSweep: DiagnoseNoApp = { swept ->
            diagnosed.add(swept)
            emptyList()
        }
        val setup = RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore(), recordSweep)
        val runner = CommandRunner(setup) { _, _, _ -> answered(screenshot) }

        RunnerSnapshotSource(runner, "Notes").capture(null)

        assertEquals(emptyList<SweptApps>(), diagnosed)
    }

    @Test
    fun `answers failed with the cli's text when the agent is unreachable`() {
        writePortFile(home, notes)

        val runner = runnerAnswering(home) { ClientResult.Refused("refused") }

        val capture = RunnerSnapshotSource(runner, "Notes").capture(null)

        val expected =
            "Could not reach Notes (pid 101): refused. " +
                "Check that the app is still running; cdb devices lists the apps that answer."
        assertEquals(Capture.Failed(expected), capture)
    }

    @Test
    fun `lists windows`() {
        writePortFile(home, notes)
        val windows = listOf(MAIN_WINDOW, SAVE_DIALOG)

        val listing = sourceAnswering { answered(CommandResult.WindowList(windows)) }.windows()

        assertEquals(WindowListing.Listed(windows), listing)
    }

    @Test
    fun `answers unavailable when the agent refuses windows`() {
        writePortFile(home, notes)
        val send = answeringInfo(inspectableInfo) { refused(AgentError.Internal("boom")) }

        val listing = RunnerSnapshotSource(runnerAnswering(home, send), "Notes").windows()

        val refusal = runnerAnswering(home, send).run("Notes", Command.ListWindows)
        assertEquals(WindowListing.Unavailable((refusal as RunOutcome.Failed).failure.message), listing)
    }

    private fun sourceAnswering(answer: (Command) -> ClientResult) =
        RunnerSnapshotSource(runnerAnswering(home, answeringInfo(inspectableInfo, answer)), "Notes")
}
