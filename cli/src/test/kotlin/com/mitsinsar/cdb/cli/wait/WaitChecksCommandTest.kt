package com.mitsinsar.cdb.cli.wait

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.SELECTOR_FEATURES
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.cli.gesture.GESTURE_INFO
import com.mitsinsar.cdb.cli.gesture.GestureCommandHarness
import com.mitsinsar.cdb.cli.gesture.GestureRun
import com.mitsinsar.cdb.cli.gesture.answered
import com.mitsinsar.cdb.cli.gesture.failed
import com.mitsinsar.cdb.cli.progress.WaitEnvironment
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.COMMAND_WAIT
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val WAIT_CHECKS_INFO =
    GESTURE_INFO.copy(
        commands = GESTURE_INFO.commands + COMMAND_WAIT,
        features = SELECTOR_FEATURES + FEATURE_ELEMENT_CHECKS,
    )

class WaitChecksCommandTest {
    @TempDir
    lateinit var home: Path

    private val save = sampleNode(name = "Save")
    private val saveTarget = TapTarget.ByText("Save", TextMatch.EXACT, index = null)

    @Test
    fun `waits for a state check to hold`() {
        val run = waitCommand(listOf("wait", "Save", "--enabled")) { answered(CommandResult.Waited(found())) }

        val holds = WaitCondition.Holds(saveTarget, ElementCheck.HasState(NodeState.ENABLED, true))
        assertEquals(listOf<Command>(Command.Wait(holds, null, 10_000, 100, 300)), run.sent)
        assertEquals(ExitCode.DONE.value, run.result.statusCode)
    }

    @Test
    fun `waits for a value check to hold`() {
        val run = waitCommand(listOf("wait", "Save", "--value-regex", "^5")) { answered(CommandResult.Waited(found())) }

        val holds = WaitCondition.Holds(saveTarget, ElementCheck.HasValue("^5", TextMatch.REGEX))
        assertEquals(listOf<Command>(Command.Wait(holds, null, 10_000, 100, 300)), run.sent)
    }

    @Test
    fun `requires the checks feature for wait enabled`() {
        val oldInfo = WAIT_CHECKS_INFO.copy(features = SELECTOR_FEATURES)

        val run = waitCommand(listOf("wait", "Save", "--enabled"), oldInfo) { answered(CommandResult.Waited(found())) }

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("checks"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits two when a check is combined with gone`() {
        val run = waitCommand(listOf("wait", "Save", "--enabled", "--gone")) { answered(CommandResult.Waited(found())) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `says which check never held when the wait expires`() {
        val timeout = AgentError.Timeout("expired", closest = listOf("Saved"), isWaitExpired = true)

        val run = waitCommand(listOf("wait", "Save", "--disabled", "--timeout", "1s")) { failed(timeout) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected = "Gave up after 1s waiting for \"Save\" to be disabled in Notes (pid 101). Closest: \"Saved\"\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `exits one naming index when a state check matches several elements`() {
        val ambiguous = AgentError.Ambiguous(listOf(save, save))

        val run = waitCommand(listOf("wait", "Save", "--enabled")) { failed(ambiguous) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("use --index to pick one"), "Stderr: ${run.result.stderr}")
    }

    private fun found() = WaitOutcome.Found(save)

    private fun waitCommand(
        arguments: List<String>,
        info: CommandResult.InfoResult = WAIT_CHECKS_INFO,
        answer: (Command) -> ClientResult,
    ): GestureRun =
        GestureCommandHarness(home, { runner -> WaitCommand(runner, WaitEnvironment({ 0L }, false)) }, info)
            .run(arguments, answer)
}
