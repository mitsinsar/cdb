package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.FindText
import com.mitsinsar.cdb.cli.SELECTOR_FEATURES
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.cli.gesture.GESTURE_INFO
import com.mitsinsar.cdb.cli.gesture.GestureCommandHarness
import com.mitsinsar.cdb.cli.gesture.GestureRun
import com.mitsinsar.cdb.cli.gesture.SAVE_ELEMENT
import com.mitsinsar.cdb.cli.gesture.TWELVE_MARKS
import com.mitsinsar.cdb.cli.gesture.answered
import com.mitsinsar.cdb.cli.gesture.failed
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.COMMAND_FIND
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.Point
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val FIND_INFO =
    GESTURE_INFO.copy(
        commands = GESTURE_INFO.commands + COMMAND_FIND,
        features = SELECTOR_FEATURES + FEATURE_ELEMENT_CHECKS,
    )

class FindCommandTest {
    @TempDir
    lateinit var home: Path

    private val first = sampleNode(name = "Row 1")
    private val second = sampleNode(name = "Row 2").copy(windowIndex = 1, value = "42")
    private val matches = CommandResult.Matches(listOf(first, second))
    private val windowBounds = Bounds(0.0, 0.0, 900.0, 400.0)
    private val label = sampleNode(name = "Save").copy(role = "label", value = "Saved", children = emptyList())
    private val button = sampleNode(name = "Save", children = listOf(label))
    private val panel = sampleNode(name = null, children = listOf(button)).copy(role = "panel", bounds = windowBounds)
    private val window = windowOf(0, "cdb sample", panel)

    @Test
    fun `sends a find with the selector and window`() {
        val run = find(listOf("find", "^Row", "--regex", "--role", "button", "-w", "1")) { answered(matches) }

        val target = TapTarget.ByText("^Row", TextMatch.REGEX, index = null, role = "button")
        assertEquals(listOf<Command>(Command.Find(target, window = windowIndex(1))), run.sent)
    }

    @Test
    fun `prints one line per match with its window`() {
        val run = find(listOf("find", "Row", "--contains")) { answered(matches) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        val expected =
            "window 0 push button \"Row 1\" 10,20 100.5x40 enabled showing\n" +
                "window 1 push button \"Row 2\" value=\"42\" 10,20 100.5x40 enabled showing\n"
        assertEquals(expected, run.result.stdout)
    }

    @Test
    fun `prints the values as they are when value is asked`() {
        val run = find(listOf("find", "Row", "--contains", "--value")) { answered(matches) }

        assertEquals("\n42\n", run.result.stdout)
    }

    @Test
    fun `prints an empty line for a match without a value`() {
        val run = find(listOf("find", "Row 1", "--value")) { answered(CommandResult.Matches(listOf(first))) }

        assertEquals("\n", run.result.stdout)
    }

    @Test
    fun `prints values unescaped`() {
        val tabbed = first.copy(value = "a\tb \"c\"")

        val run = find(listOf("find", "Row 1", "--value")) { answered(CommandResult.Matches(listOf(tabbed))) }

        assertEquals("a\tb \"c\"\n", run.result.stdout)
    }

    @Test
    fun `prints the protocol result when json is asked`() {
        val run = find(listOf("find", "--json", "Row", "--contains")) { answered(matches) }

        assertEquals(CommandResultCodec.encode(matches) + "\n", run.result.stdout)
    }

    @Test
    fun `exits one with the closest matches when nothing matches`() {
        val miss = AgentError.NotFound(listOf("Row 1", "Row 2"), MissingSubject.ELEMENT)

        val run = find(listOf("find", "Rw")) { failed(miss) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("", run.result.stdout)
        assertEquals("No element \"Rw\" in Notes (pid 101). Closest: \"Row 1\", \"Row 2\"\n", run.result.stderr)
    }

    @Test
    fun `hints at scroll --to when find matches only scrolled-out elements`() {
        val miss = AgentError.NotFound(emptyList(), reason = NotFoundReason.ONLY_SCROLLED_OUT, count = 3)

        val run = find(listOf("find", "Save")) { failed(miss) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected =
            "No element \"Save\" in Notes (pid 101).\n" +
                "3 matches are scrolled out of view; bring one in with cdb scroll --to \"Save\"\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `says one match is scrolled out when only one is`() {
        val miss = AgentError.NotFound(emptyList(), reason = NotFoundReason.ONLY_SCROLLED_OUT, count = 1)

        val run = find(listOf("find", "Save")) { failed(miss) }

        assertTrue(run.result.stderr.contains("1 match is scrolled out of view;"), run.result.stderr)
    }

    @Test
    fun `exits two when value is combined with json`() {
        val run = find(listOf("find", "Row", "--value", "--json")) { answered(matches) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains(FindText.VALUE_WITH_JSON), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits two when at is given`() {
        val run = find(listOf("find", "Row", "--at", "1,2")) { answered(matches) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--at"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits two when no selector is given`() {
        val run = find(listOf("find")) { answered(matches) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits two when text and tag are both given`() {
        val run = find(listOf("find", "Row", "--tag", "row")) { answered(matches) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits two when regex is given without text`() {
        val run = find(listOf("find", "--role", "button", "--regex")) { answered(matches) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits three when the agent does not know find`() {
        val oldInfo = FIND_INFO.copy(commands = GESTURE_INFO.commands)

        val run = find(listOf("find", "Row"), oldInfo) { answered(matches) }

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `prints the elements at a point`() {
        val run = find(listOf("find", "--at", "50,40")) { answered(treeOf(window)) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        val expected =
            "window 0 label \"Save\" value=\"Saved\" 10,20 100.5x40 enabled showing\n" +
                "window 0 push button \"Save\" 10,20 100.5x40 enabled showing\n" +
                "window 0 panel 0,0 900x400 enabled showing\n"
        assertEquals(expected, run.result.stdout)
    }

    @Test
    fun `prints them as json`() {
        val run = find(listOf("find", "--at", "50,40", "--json")) { answered(treeOf(window)) }

        val nodes = listOf(label, button.copy(children = emptyList()), panel.copy(children = emptyList()))
        assertEquals(CommandResultCodec.encode(CommandResult.Matches(nodes)) + "\n", run.result.stdout)
    }

    @Test
    fun `prints values at a point`() {
        val run = find(listOf("find", "--at", "50,40", "--value")) { answered(treeOf(window)) }

        assertEquals("Saved\n\n\n", run.result.stdout)
    }

    @Test
    fun `exits one when only the window is there`() {
        val run = find(listOf("find", "--at", "950,20")) { answered(treeOf(window)) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("", run.result.stdout)
        val search = PointSearch("Notes (pid 101)", Point(950.0, 20.0))
        assertEquals(FindText.nothingAt(search, window) + "\n", run.result.stderr)
    }

    @Test
    fun `exits two when several windows are showing`() {
        val dialog = windowOf(1, "Dialog", panel.copy(windowIndex = 1))

        val run = find(listOf("find", "--at", "50,40")) { answered(treeOf(window, dialog)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val search = PointSearch("Notes (pid 101)", Point(50.0, 40.0))
        assertEquals(FindText.severalWindowsAt(search, listOf(window, dialog), "-w") + "\n", run.result.stderr)
    }

    @Test
    fun `sends the window flag with the dump`() {
        val run = find(listOf("find", "--at", "50,40", "-w", "1")) { answered(treeOf(window)) }

        assertEquals(listOf<Command>(Command.Dump(windowIndex(1))), run.sent)
    }

    @Test
    fun `warns when the tree is partial`() {
        val partial = treeOf(window).copy(isComplete = false)

        val run = find(listOf("find", "--at", "50,40")) { answered(partial) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains(CliText.PARTIAL_TREE), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `finds a numbered element`() {
        val run = findNumbered(listOf("find", "--mark", "12")) { answered(CommandResult.Matches(listOf(first))) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals(listOf<Command>(Command.Find(TapTarget.ByMark(12, SAVE_ELEMENT), window = null)), run.sent)
    }

    @Test
    fun `refuses a number from another window`() {
        val run = findNumbered(listOf("find", "--mark", "12", "-w", "1")) { error("No request expected") }

        val expected =
            "Element 12 (push button \"Save\") is in window 0 of the numbered screenshot, but -w names window 1. " +
                "Leave out -w: the number already names its window.\n"
        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(expected, run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `says a numbered element moved`() {
        val run = findNumbered(listOf("find", "--mark", "12")) { failed(AgentError.NotFound(listOf("Saved"))) }

        val expected =
            "Element 12 (push button \"Save\") is no longer where the numbered screenshot showed it in " +
                "Notes (pid 101): the screen changed. Now there: \"Saved\". " +
                "Take a new numbered screenshot: cdb screenshot --marks\n"
        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `notes a first-segment match`() {
        val merged = CommandResult.Matches(listOf(sampleNode(name = "Save, Ctrl+S")))

        val run = find(listOf("find", "Save")) { answered(merged) }

        assertEquals("Matched \"Save\" to \"Save, Ctrl+S\"\n", run.result.stderr)
    }

    @Test
    fun `notes nothing for an exact match`() {
        val exact = CommandResult.Matches(listOf(sampleNode(name = "Save")))

        val run = find(listOf("find", "Save")) { answered(exact) }

        assertEquals("", run.result.stderr)
    }

    @Test
    fun `cuts a long matched name in the note`() {
        val long = "Save, " + "x".repeat(80)

        val run = find(listOf("find", "Save")) { answered(CommandResult.Matches(listOf(sampleNode(name = long)))) }

        assertEquals("Matched \"Save\" to \"${long.take(60)}…\"\n", run.result.stderr)
    }

    @Test
    fun `notes nothing for a contains match`() {
        val merged = CommandResult.Matches(listOf(sampleNode(name = "Save, Ctrl+S")))

        val run = find(listOf("find", "Save", "--contains")) { answered(merged) }

        assertEquals("", run.result.stderr)
    }

    private fun findNumbered(
        arguments: List<String>,
        answer: (Command) -> ClientResult,
    ): GestureRun {
        val info = FIND_INFO.copy(features = FIND_INFO.features + FEATURE_SELECTOR_MARK)
        val harness = GestureCommandHarness(home, { runner -> FindCommand(runner) }, info)
        harness.rememberMarks(TWELVE_MARKS)
        return harness.run(arguments, answer)
    }

    private fun windowOf(
        index: Int,
        title: String,
        content: UiNode,
    ): WindowTree {
        val frame = sampleNode(name = title, children = listOf(content)).copy(role = "frame", bounds = windowBounds)
        return WindowTree(index, title, frame)
    }

    private fun treeOf(vararg windows: WindowTree) = CommandResult.TreeResult(windows.toList(), hasTestTags = true)

    private fun find(
        arguments: List<String>,
        info: CommandResult.InfoResult = FIND_INFO,
        answer: (Command) -> ClientResult,
    ): GestureRun = GestureCommandHarness(home, { runner -> FindCommand(runner) }, info).run(arguments, answer)

    private fun windowIndex(index: Int) = WindowSelector.ByIndex(index)
}
