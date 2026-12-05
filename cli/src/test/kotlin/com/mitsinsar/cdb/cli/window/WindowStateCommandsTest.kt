package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.subcommands
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WindowRefusal
import com.mitsinsar.cdb.protocol.window.WindowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class WindowStateCommandsTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { CommandTestHarness(home, ::windowGroup) }
    private val minimised = MAIN_WINDOW.copy(states = listOf(WindowState.MINIMISED))
    private val focused = MAIN_WINDOW.copy(states = listOf(WindowState.FOCUSED))
    private val showingWithDialog = listOf(MAIN_WINDOW, SAVE_DIALOG)

    @Test
    fun `minimises the window`() {
        val run = harness.run(listOf("window", "minimise")) { answered(CommandResult.WindowChanged(minimised)) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals("Minimised window 0 \"cdb sample\" of SampleAppKt (pid 4812).\n", run.result.stdout)
        assertEquals(listOf<Command>(Command.ChangeWindow(null, WindowChange.Minimise)), run.sent)
    }

    @Test
    fun `accepts minimize as another name`() {
        val run = harness.run(listOf("window", "minimize")) { answered(CommandResult.WindowChanged(minimised)) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals(listOf<Command>(Command.ChangeWindow(null, WindowChange.Minimise)), run.sent)
    }

    @Test
    fun `restores the window`() {
        val run = harness.run(listOf("window", "restore")) { answered(CommandResult.WindowChanged(MAIN_WINDOW)) }

        assertEquals("Restored window 0 \"cdb sample\" of SampleAppKt (pid 4812).\n", run.result.stdout)
        assertEquals(listOf<Command>(Command.ChangeWindow(null, WindowChange.Restore)), run.sent)
    }

    @Test
    fun `focuses the window`() {
        val run = harness.run(listOf("window", "focus")) { answered(CommandResult.WindowChanged(focused)) }

        assertEquals("Focused window 0 \"cdb sample\" of SampleAppKt (pid 4812).\n", run.result.stdout)
        assertEquals(listOf<Command>(Command.ChangeWindow(null, WindowChange.Focus)), run.sent)
    }

    @Test
    fun `focuses the positional window by title`() {
        val run = harness.run(listOf("window", "focus", "Settings")) { answered(CommandResult.WindowChanged(focused)) }

        val expected = Command.ChangeWindow(WindowSelector.ByTitle("Settings"), WindowChange.Focus)
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `exits 2 naming both when the window is given as an argument and with -w`() {
        val run =
            harness.run(listOf("window", "focus", "Settings", "-w", "1")) {
                answered(CommandResult.WindowChanged(focused))
            }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected =
            "The window is given twice: window \"Settings\" as an argument and window 1 with -w. Give it once."
        assertTrue(run.result.stderr.contains(expected), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits 1 when the window did not get focus`() {
        val run = harness.run(listOf("window", "focus")) { answered(CommandResult.WindowChanged(MAIN_WINDOW)) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("did not get keyboard focus"), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `names the modal dialog that keeps the focus`() {
        val run =
            harness.run(listOf("window", "focus")) { command ->
                if (command == Command.ListWindows) return@run answered(CommandResult.WindowList(showingWithDialog))
                answered(CommandResult.WindowChanged(MAIN_WINDOW))
            }

        val expected =
            "Window 0 \"cdb sample\" of SampleAppKt (pid 4812) did not get keyboard focus: " +
                "window 1 \"Save changes?\" is a modal dialog, " +
                "and it keeps the focus until it is answered or closed. " +
                "Run cdb windows -a 4812 to see it.\n"
        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `exits 2 when the window cannot be minimised`() {
        val refused = CommandResult.WindowRefused(MAIN_WINDOW, WindowRefusal.STATE_NOT_SUPPORTED)

        val run = harness.run(listOf("window", "minimise")) { answered(refused) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.startsWith("This system does not let Java"), "Stderr: ${run.result.stderr}")
    }

    private fun windowGroup(runner: CommandRunner) = listOf(WindowCommand().subcommands(windowChangeCommands(runner)))
}
