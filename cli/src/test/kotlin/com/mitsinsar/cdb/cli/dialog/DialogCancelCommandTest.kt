package com.mitsinsar.cdb.cli.dialog

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.window.answered
import com.mitsinsar.cdb.cli.window.failed
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class DialogCancelCommandTest {
    @TempDir
    lateinit var home: Path

    private var osName = MAC_OS_NAME
    private val harness by lazy { dialogHarness(home, DialogEnvironment(Path.of("/work"), osName)) }

    @Test
    fun `prints the cancelled dialog`() {
        val run = harness.run(listOf("dialog", "cancel")) { cancelled() }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals("Cancelled \"Open\"\n", run.result.stdout)
        assertEquals(listOf<Command>(Command.DialogCancel(null)), run.sent)
    }

    @Test
    fun `sends the window that was asked for`() {
        val run = harness.run(listOf("dialog", "cancel", "-w", "Save as")) { cancelled() }

        assertEquals(listOf<Command>(Command.DialogCancel(WindowSelector.ByTitle("Save as"))), run.sent)
    }

    @Test
    fun `prints the macOS panel note on stderr on macOS`() {
        val run = harness.run(listOf("dialog", "cancel")) { cancelled() }

        assertEquals("$MAC_PANEL_NOTE\n", run.result.stderr)
    }

    @Test
    fun `prints the system dialog note on other systems`() {
        osName = LINUX_OS_NAME

        val run = harness.run(listOf("dialog", "cancel")) { cancelled() }

        assertEquals("$OTHER_PANEL_NOTE\n", run.result.stderr)
    }

    @Test
    fun `exits 1 with the showing windows when no file dialog is open`() {
        val missing = AgentError.NotFound(listOf("Main"), MissingSubject.FILE_DIALOG)

        val run = harness.run(listOf("dialog", "cancel")) { failed(missing) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("No file dialog open in SampleAppKt (pid 4812). Showing: \"Main\"\n", run.result.stderr)
    }

    @Test
    fun `exits 3 naming the agent as too old when it does not know the command`() {
        harness.info = CommandResult.InfoResult("0.3.0", windowCount = 1, SLICE_ONE_COMMANDS)

        val run = harness.run(listOf("dialog", "cancel")) { cancelled() }

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("doesn't support dialogCancel"), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `prints the json result`() {
        val run = harness.run(listOf("dialog", "cancel", "--json")) { cancelled() }

        val json = run.result.stdout
        assertTrue(json.contains("\"action\":\"cancelled\""), json)
        assertTrue(json.contains("\"paths\":[]"), json)
        assertTrue(json.contains("\"title\":\"Open\""), json)
    }

    private fun cancelled() = answered(CommandResult.FileDialogCancelled(OPEN_DIALOG))
}
