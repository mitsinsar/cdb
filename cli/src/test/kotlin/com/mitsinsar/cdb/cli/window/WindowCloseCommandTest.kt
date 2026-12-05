package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.subcommands
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.dialog.CLI_FILE_DIALOG_NAMES
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WindowRefusal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class WindowCloseCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { CommandTestHarness(home, ::windowGroup) }
    private val dialog = SAVE_DIALOG.copy(title = "Dialog")
    private val lostAnswer = ClientResult.Unreachable("the agent closed the connection")
    private var isStderrTerminal = false

    @Test
    fun `prints the closed window`() {
        val run = harness.run(listOf("window", "close", "-w", "Dialog")) { answered(closed(isClosed = true)) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals("Closed window 1 \"Dialog\" of SampleAppKt (pid 4812).\n", run.result.stdout)
        val expected = Command.ChangeWindow(WindowSelector.ByTitle("Dialog"), WindowChange.Close(5_000L))
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `closes the positional window`() {
        val run = harness.run(listOf("window", "close", "1")) { answered(closed(isClosed = true)) }

        assertEquals("Closed window 1 \"Dialog\" of SampleAppKt (pid 4812).\n", run.result.stdout)
        val expected = Command.ChangeWindow(WindowSelector.ByIndex(1), WindowChange.Close(5_000L))
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `window close on a file dialog exits 2 with the file dialog hint`() {
        val refused = CommandResult.WindowRefused(dialog, WindowRefusal.FILE_DIALOG)

        val run = harness.run(listOf("window", "close", "-w", "Dialog")) { answered(refused) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains(CLI_FILE_DIALOG_NAMES.hint("Dialog")), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `reports waiting on stderr when stderr is a terminal`() {
        isStderrTerminal = true

        val run = harness.run(listOf("window", "close", "-w", "Dialog")) { answered(closed(isClosed = true)) }

        assertEquals("Waiting for window \"Dialog\" of SampleAppKt (pid 4812) to close…\n", run.result.stderr)
    }

    @Test
    fun `stays quiet on stderr when stderr is not a terminal`() {
        val run = harness.run(listOf("window", "close", "-w", "Dialog")) { answered(closed(isClosed = true)) }

        assertEquals("", run.result.stderr)
    }

    @Test
    fun `prints that the app exited`() {
        val run = harness.run(listOf("window", "close", "-w", "0")) { lostAnswer }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals("Closed window 0 of SampleAppKt (pid 4812); the app exited.\n", run.result.stdout)
    }

    @Test
    fun `exits 1 when the window is still open`() {
        val run = harness.run(listOf("window", "close", "-w", "1")) { answered(closed(isClosed = false)) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected =
            "Window 1 \"Dialog\" of SampleAppKt (pid 4812) is still open 5s after it was asked to close. " +
                "It may be asking something, such as whether to save: run cdb windows -a 4812 to see what it shows.\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `names a minute wait in minutes when the window is still open`() {
        val run =
            harness.run(listOf("window", "close", "-w", "1", "--timeout", "60s")) { answered(closed(isClosed = false)) }

        assertTrue(run.result.stderr.contains(" is still open 1m after it was asked to close."), run.result.stderr)
    }

    @Test
    fun `exits 2 on a timeout over a minute`() {
        val run = harness.run(listOf("window", "close", "--timeout", "2m")) { answered(closed(isClosed = true)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected = "--timeout needs a duration of at most 1m, not 2m."
        assertTrue(run.result.stderr.contains(expected), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `prints json with closed and appExited`() {
        val run = harness.run(listOf("window", "close", "--json")) { lostAnswer }

        val expected = "{\"name\":\"SampleAppKt\",\"pid\":4812,\"window\":null,\"closed\":true,\"appExited\":true}\n"
        assertEquals(expected, run.result.stdout)
    }

    private fun closed(isClosed: Boolean) = CommandResult.WindowClosed(dialog, isClosed)

    private fun windowGroup(runner: CommandRunner) =
        listOf(
            WindowCommand().subcommands(
                WindowCloseCommand(
                    allAliveAppDirectory(home),
                    WindowCommandSetup(runner, { _, _ -> true }, isStderrTerminal),
                ),
            ),
        )
}
