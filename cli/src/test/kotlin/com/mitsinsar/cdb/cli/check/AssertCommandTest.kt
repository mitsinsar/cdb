package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.ExitCode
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
import com.mitsinsar.cdb.protocol.request.COMMAND_ASSERT
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val ASSERT_INFO =
    GESTURE_INFO.copy(
        commands = GESTURE_INFO.commands + COMMAND_ASSERT,
        features = SELECTOR_FEATURES + FEATURE_ELEMENT_CHECKS,
    )

class AssertCommandTest {
    @TempDir
    lateinit var home: Path

    private val locked = sampleNode(name = "Locked").copy(states = setOf(NodeState.SHOWING))
    private val save = sampleNode(name = "Save")
    private val saveTarget = TapTarget.ByText("Save", TextMatch.EXACT, index = null)

    @Test
    fun `asserts the element exists when no check flag is given`() {
        val run = assertCommand(listOf("assert", "Save")) { answered(CommandResult.Asserted(save)) }

        assertEquals(listOf<Command>(Command.Assert(saveTarget, ElementCheck.Exists, window = null)), run.sent)
        assertEquals("Asserted push button \"Save\" exists\n", run.result.stdout)
    }

    @Test
    fun `sends a disabled check with the window`() {
        val run = assertCommand(listOf("assert", "Locked", "--disabled", "-w", "1")) { answered(asserted(locked)) }

        val target = TapTarget.ByText("Locked", TextMatch.EXACT, index = null)
        val check = ElementCheck.HasState(NodeState.ENABLED, false)
        assertEquals(listOf<Command>(Command.Assert(target, check, WindowSelector.ByIndex(1))), run.sent)
    }

    @Test
    fun `prints a line for a passed state check`() {
        val run = assertCommand(listOf("assert", "Locked", "--disabled")) { answered(asserted(locked)) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals("Asserted push button \"Locked\" is disabled\n", run.result.stdout)
    }

    @Test
    fun `prints a line for a passed value check`() {
        val volume = sampleNode(name = "Volume").copy(value = "50")

        val run = assertCommand(listOf("assert", "Volume", "--value", "50")) { answered(asserted(volume)) }

        assertEquals("Asserted push button \"Volume\" has value \"50\"\n", run.result.stdout)
    }

    @Test
    fun `prints a line for a passed gone check`() {
        val run = assertCommand(listOf("assert", "Save", "--gone")) { answered(CommandResult.Asserted(null)) }

        assertEquals("Asserted text \"Save\" is gone\n", run.result.stdout)
    }

    @Test
    fun `prints the protocol result when json is asked`() {
        val result = asserted(locked)

        val run = assertCommand(listOf("assert", "--json", "Locked", "--disabled")) { answered(result) }

        assertEquals(CommandResultCodec.encode(result) + "\n", run.result.stdout)
    }

    @Test
    fun `exits one saying what was found when the check fails`() {
        val error = AgentError.CheckFailed(ElementCheck.HasState(NodeState.ENABLED, false), save)

        val run = assertCommand(listOf("assert", "Save", "--disabled")) { failed(error) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("", run.result.stdout)
        val expected = "Expected push button \"Save\" in Notes (pid 101) to be disabled, but it is enabled\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `exits one with the closest matches when nothing matches`() {
        val miss = AgentError.NotFound(listOf("Save"), MissingSubject.ELEMENT)

        val run = assertCommand(listOf("assert", "Sve")) { failed(miss) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("No element \"Sve\" in Notes (pid 101). Closest: \"Save\"\n", run.result.stderr)
    }

    @Test
    fun `exits two when two check flags are given`() {
        val run = assertCommand(listOf("assert", "Save", "--enabled", "--focused")) { answered(asserted(save)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains(CheckRefusalText.oneCheck(CHECK_FLAGS)), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits two when gone is combined with a check flag`() {
        val run = assertCommand(listOf("assert", "Save", "--gone", "--enabled")) { answered(asserted(save)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits two when the value pattern does not compile`() {
        val run = assertCommand(listOf("assert", "Save", "--value-regex", "(")) { answered(asserted(save)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--value-regex needs a valid pattern"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits two when an index is given with gone`() {
        val run = assertCommand(listOf("assert", "Save", "--gone", "--index", "1")) { answered(asserted(save)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains(CheckRefusalText.goneTakesNoIndex(ASSERT_FLAGS)), run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits one naming index when a state check matches several elements`() {
        val ambiguous = AgentError.Ambiguous(listOf(save, save))

        val run = assertCommand(listOf("assert", "Save", "--disabled")) { failed(ambiguous) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("use --index to pick one"), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `exits two when no selector is given`() {
        val run = assertCommand(listOf("assert", "--disabled")) { answered(asserted(save)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits two when at is given`() {
        val run = assertCommand(listOf("assert", "Save", "--at", "1,2")) { answered(asserted(save)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits three when the agent does not know assert`() {
        val oldInfo = ASSERT_INFO.copy(commands = GESTURE_INFO.commands)

        val run = assertCommand(listOf("assert", "Save"), oldInfo) { answered(asserted(save)) }

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `asserts on a numbered element`() {
        val info = ASSERT_INFO.copy(features = ASSERT_INFO.features + FEATURE_SELECTOR_MARK)
        val harness = GestureCommandHarness(home, { runner -> AssertCommand(runner) }, info)
        harness.rememberMarks(TWELVE_MARKS)

        val run = harness.run(listOf("assert", "--mark", "12", "--enabled")) { answered(asserted(save)) }

        val check = ElementCheck.HasState(NodeState.ENABLED, true)
        assertEquals(listOf<Command>(Command.Assert(TapTarget.ByMark(12, SAVE_ELEMENT), check, null)), run.sent)
        assertEquals("Asserted push button \"Save\" is enabled\n", run.result.stdout)
    }

    @Test
    fun `names the numbered element when its assert fails`() {
        val info = ASSERT_INFO.copy(features = ASSERT_INFO.features + FEATURE_SELECTOR_MARK)
        val harness = GestureCommandHarness(home, { runner -> AssertCommand(runner) }, info)
        harness.rememberMarks(TWELVE_MARKS)
        val miss = AgentError.NotFound(listOf("Cancel"), MissingSubject.ELEMENT)

        val run = harness.run(listOf("assert", "--mark", "12", "--enabled")) { failed(miss) }

        val expected =
            "Element 12 (push button \"Save\") is no longer where the numbered screenshot showed it " +
                "in Notes (pid 101): the screen changed. Now there: \"Cancel\". " +
                "Take a new numbered screenshot: cdb screenshot --marks\n"
        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals(expected, run.result.stderr)
    }

    private fun asserted(node: UiNode) = CommandResult.Asserted(node)

    private fun assertCommand(
        arguments: List<String>,
        info: CommandResult.InfoResult = ASSERT_INFO,
        answer: (Command) -> ClientResult,
    ): GestureRun = GestureCommandHarness(home, { runner -> AssertCommand(runner) }, info).run(arguments, answer)
}
