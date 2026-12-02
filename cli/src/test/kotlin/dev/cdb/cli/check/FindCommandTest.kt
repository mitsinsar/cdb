package dev.cdb.cli.check

import dev.cdb.cli.CliText
import dev.cdb.cli.ExitCode
import dev.cdb.cli.FindText
import dev.cdb.cli.SELECTOR_FEATURES
import dev.cdb.cli.dump.sampleNode
import dev.cdb.cli.gesture.GESTURE_INFO
import dev.cdb.cli.gesture.GestureCommandHarness
import dev.cdb.cli.gesture.GestureRun
import dev.cdb.cli.gesture.answered
import dev.cdb.cli.gesture.failed
import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.request.COMMAND_FIND
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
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
