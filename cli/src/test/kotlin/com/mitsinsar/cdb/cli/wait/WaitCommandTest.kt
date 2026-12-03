package com.mitsinsar.cdb.cli.wait

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.SELECTOR_FEATURES
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class WaitCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { WaitCommandHarness(home) }

    @Test
    fun `waits for a text that starts with an at sign`() {
        writePortFile(home, harness.notes)

        harness.run(
            listOf("wait", "@team"),
        ) { harness.answered(CommandResult.Waited(WaitOutcome.Found(harness.saved))) }

        val appears = WaitCondition.Appears(TapTarget.ByText("@team", TextMatch.EXACT, index = null))
        assertEquals(
            listOf(Command.Wait(appears, window = null, 10_000, pollMs = 100, quietForMs = 300)),
            harness.sentWaits,
        )
    }

    @Test
    fun `waits for the element chosen by role`() {
        writePortFile(home, harness.notes)
        harness.agentInfo = harness.waitingInfo.copy(features = SELECTOR_FEATURES)

        harness.run(listOf("wait", "--role", "button")) {
            harness.answered(CommandResult.Waited(WaitOutcome.Found(harness.saved)))
        }

        val appears = WaitCondition.Appears(TapTarget.ByRole("button", index = null))
        assertEquals(
            listOf(Command.Wait(appears, window = null, 10_000, pollMs = 100, quietForMs = 300)),
            harness.sentWaits,
        )
    }

    @Test
    fun `prints found with the elapsed time`() {
        writePortFile(home, harness.notes)

        val result =
            harness.run(listOf("wait", "Saved")) {
                harness.answered(CommandResult.Waited(WaitOutcome.Found(harness.saved)))
            }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("Found push button \"Saved\" after 1.2s\n", result.stdout)
    }

    @Test
    fun `prints the protocol result and the elapsed time as json`() {
        writePortFile(home, harness.notes)

        val result =
            harness.run(listOf("wait", "--idle", "--json")) {
                harness.answered(CommandResult.Waited(WaitOutcome.Idle))
            }

        assertEquals("{\"kind\":\"waited\",\"outcome\":{\"kind\":\"idle\"},\"elapsedMs\":1234}\n", result.stdout)
    }

    @Test
    fun `sends the condition, window and durations`() {
        writePortFile(home, harness.notes)
        val arguments =
            listOf("wait", "--tag", "spinner", "--gone", "-w", "Editor", "--timeout", "30s", "--poll", "50ms")

        harness.run(arguments) { harness.answered(CommandResult.Waited(WaitOutcome.Gone)) }

        val gone = WaitCondition.Gone(TapTarget.ByTag("spinner", index = null))
        val expected = Command.Wait(gone, WindowSelector.ByTitle("Editor"), 30_000, pollMs = 50, quietForMs = 300)
        assertEquals(listOf(expected), harness.sentWaits)
    }

    @Test
    fun `prints the closest names on timeout and exits one`() {
        writePortFile(home, harness.notes)
        val timeout = AgentError.Timeout("Timed out after 10.0s", listOf("Save", "Saving"), isWaitExpired = true)

        val result = harness.run(listOf("wait", "Saved")) { harness.failed(timeout) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val expected = "Gave up after 10s waiting for \"Saved\" in Notes (pid 101). Closest: \"Save\", \"Saving\"\n"
        assertEquals(expected, result.stderr)
    }

    @Test
    fun `says what kept the app busy when an idle wait times out`() {
        writePortFile(home, harness.notes)
        val busy = "Something keeps recomposing or animating"
        val timeout = AgentError.Timeout("Timed out after 1.0s", busy = busy, isWaitExpired = true)

        val result = harness.run(listOf("wait", "--idle", "--timeout", "1s")) { harness.failed(timeout) }

        val expected =
            "Gave up after 1s waiting for Notes (pid 101) to go idle: something keeps recomposing or animating\n"
        assertEquals(expected, result.stderr)
    }

    @Test
    fun `passes the agent's reason through when a timeout is not the wait expiring`() {
        writePortFile(home, harness.notes)
        val slotsFull = AgentError.Timeout("The agent is already serving 2 waits")

        val result = harness.run(listOf("wait", "Saved", "--timeout", "0")) { harness.failed(slotsFull) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals("Notes (pid 101) did not finish in time: The agent is already serving 2 waits\n", result.stderr)
    }

    @Test
    fun `names the missing element when a change has nothing to watch`() {
        writePortFile(home, harness.notes)

        val result =
            harness.run(listOf("wait", "Count", "--changes")) {
                harness.failed(AgentError.NotFound(listOf("Count: 0")))
            }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals("No element \"Count\" in Notes (pid 101). Closest: \"Count: 0\"\n", result.stderr)
    }

    @Test
    fun `says the agent is too old when it lacks wait`() {
        writePortFile(home, harness.notes)
        harness.agentInfo = CommandResult.InfoResult("0.1.0", windowCount = 1, commands = SLICE_ONE_COMMANDS)

        val result = harness.run(listOf("wait", "Saved")) { harness.answered(CommandResult.Waited(WaitOutcome.Gone)) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        val expected =
            "The agent in Notes (pid 101) is older and doesn't support wait; relaunch it with cdb launch\n"
        assertEquals(expected, result.stderr)
        assertEquals(emptyList<Command.Wait>(), harness.sentWaits)
    }

    @Test
    fun `exits three naming the app when the connection drops mid-wait`() {
        writePortFile(home, harness.notes)

        val result =
            harness.run(
                listOf("wait", "Saved"),
            ) { ClientResult.Unreachable("the agent closed the connection") }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertTrue(result.stderr.startsWith("Could not reach Notes (pid 101): "), "Stderr: ${result.stderr}")
    }

    @Test
    fun `prints no progress when stderr is not a terminal`() {
        writePortFile(home, harness.notes)

        val result =
            harness.run(listOf("wait", "Saved")) {
                harness.answered(CommandResult.Waited(WaitOutcome.Found(harness.saved)))
            }

        assertEquals("", result.stderr)
    }
}
