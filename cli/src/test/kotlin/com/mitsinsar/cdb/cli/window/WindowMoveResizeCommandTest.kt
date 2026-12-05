package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.subcommands
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class WindowMoveResizeCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { CommandTestHarness(home, ::windowGroup) }
    private val dialog = SAVE_DIALOG.copy(title = "Dialog")

    @Test
    fun `moves the window and says where`() {
        val moved = dialog.copy(bounds = Bounds(100.0, 80.0, 360.0, 160.0))

        val run = harness.run(listOf("window", "move", "100,80", "-w", "1")) { answered(changed(moved)) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals("Moved window 1 \"Dialog\" of SampleAppKt (pid 4812) to 100,80.\n", run.result.stdout)
        val expected = Command.ChangeWindow(WindowSelector.ByIndex(1), WindowChange.Move(100, 80))
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `resizes the window and says to what`() {
        val resized = dialog.copy(bounds = Bounds(120.0, 80.0, 400.0, 250.0))

        val run = harness.run(listOf("window", "resize", "400x250", "-w", "Dialog")) { answered(changed(resized)) }

        assertEquals("Resized window 1 \"Dialog\" of SampleAppKt (pid 4812) to 400x250.\n", run.result.stdout)
        val expected = Command.ChangeWindow(WindowSelector.ByTitle("Dialog"), WindowChange.Resize(400, 250))
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `moves the positional window to two numbers`() {
        val run = harness.run(listOf("window", "move", "1", "100", "80")) { answered(changed(dialog)) }

        val expected = Command.ChangeWindow(WindowSelector.ByIndex(1), WindowChange.Move(100, 80))
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `resizes the positional window to two numbers`() {
        val run = harness.run(listOf("window", "resize", "1", "800", "600")) { answered(changed(dialog)) }

        val expected = Command.ChangeWindow(WindowSelector.ByIndex(1), WindowChange.Resize(800, 600))
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `exits 2 when resize gets a size and a stray number`() {
        val run = harness.run(listOf("window", "resize", "800x600", "600")) { answered(changed(dialog)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits 1 when the window is elsewhere and prints json anyway`() {
        val kept = MAIN_WINDOW.copy(bounds = Bounds(0.0, 25.0, 900.0, 400.0))

        val run = harness.run(listOf("window", "move", "--json", "--", "-100,-100")) { answered(changed(kept)) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val json =
            "{\"name\":\"SampleAppKt\",\"pid\":4812,\"window\":{\"index\":0,\"title\":\"cdb sample\"," +
                "\"kind\":\"frame\",\"bounds\":{\"x\":0,\"y\":25,\"width\":900,\"height\":400}," +
                "\"scale\":2,\"states\":[],\"owner\":null,\"fileDialog\":null}}\n"
        assertEquals(json, run.result.stdout)
        assertTrue(run.result.stderr.contains("is at 0,25, not -100,-100"), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `exits 2 on a malformed position`() {
        val run = harness.run(listOf("window", "move", "100")) { answered(changed(MAIN_WINDOW)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected = "Give the position as x,y in screen points, such as 100,80, not \"100\"."
        assertTrue(run.result.stderr.contains(expected), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits 1 listing the windows when several are showing`() {
        val several = AgentError.Ambiguous(emptyList(), listOf(MAIN_WINDOW, dialog.copy(kind = MAIN_WINDOW.kind)))

        val run = harness.run(listOf("window", "move", "100,80")) { failed(several) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected =
            "SampleAppKt (pid 4812) has 2 windows; name one with -w:\n" +
                "  0  frame  \"cdb sample\"\n" +
                "  1  frame  \"Dialog\"\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `exits 1 listing the windows that share the title`() {
        val untitled = MAIN_WINDOW.copy(title = "Untitled")
        val several = AgentError.Ambiguous(emptyList(), listOf(untitled, untitled.copy(index = 1)))

        val run = harness.run(listOf("window", "move", "100,80", "-w", "Untitled")) { failed(several) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected =
            "2 windows of SampleAppKt (pid 4812) are titled \"Untitled\"; name one by index with -w:\n" +
                "  0  frame  \"Untitled\"\n" +
                "  1  frame  \"Untitled\"\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `prints the subcommands for window alone`() {
        val run = harness.run(listOf("window")) { answered(changed(MAIN_WINDOW)) }

        assertTrue(run.result.output.contains("move"), "Output: ${run.result.output}")
        assertTrue(run.result.output.contains("resize"), "Output: ${run.result.output}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    private fun windowGroup(runner: CommandRunner) = listOf(WindowCommand().subcommands(windowChangeCommands(runner)))

    private fun changed(window: WindowInfo) = CommandResult.WindowChanged(window)
}
