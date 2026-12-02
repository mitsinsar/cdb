package dev.cdb.cli.wait

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.SELECTOR_FEATURES
import dev.cdb.cli.WaitRefusalText
import dev.cdb.cli.WaitText
import dev.cdb.cli.dump.sampleNode
import dev.cdb.cli.gesture.SAVE_ELEMENT
import dev.cdb.cli.gesture.TWELVE_MARKS
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.protocol.request.COMMAND_WAIT
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.FEATURE_SELECTOR_MARK
import dev.cdb.protocol.request.SHORTEST_WAIT_POLL_MS
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.request.WaitCondition
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val WAIT_MILLIS = 1_234L

class WaitCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val saved = sampleNode(name = "Saved")
    private val waitingInfo = CommandResult.InfoResult("0.2.0", windowCount = 1, SLICE_ONE_COMMANDS + COMMAND_WAIT)
    private val sentWaits = mutableListOf<Command.Wait>()
    private var nowMs = 0L
    private var agentInfo = waitingInfo
    private val marks = MemoryMarkStore()

    @Test
    fun `waits for a text that starts with an at sign`() {
        writePortFile(home, notes)

        run(listOf("wait", "@team")) { answered(CommandResult.Waited(WaitOutcome.Found(saved))) }

        val appears = WaitCondition.Appears(TapTarget.ByText("@team", TextMatch.EXACT, index = null))
        assertEquals(listOf(Command.Wait(appears, window = null, 10_000, pollMs = 100, quietForMs = 300)), sentWaits)
    }

    @Test
    fun `waits for the element chosen by role`() {
        writePortFile(home, notes)
        agentInfo = waitingInfo.copy(features = SELECTOR_FEATURES)

        run(listOf("wait", "--role", "button")) { answered(CommandResult.Waited(WaitOutcome.Found(saved))) }

        val appears = WaitCondition.Appears(TapTarget.ByRole("button", index = null))
        assertEquals(listOf(Command.Wait(appears, window = null, 10_000, pollMs = 100, quietForMs = 300)), sentWaits)
    }

    @Test
    fun `prints found with the elapsed time`() {
        writePortFile(home, notes)

        val result = run(listOf("wait", "Saved")) { answered(CommandResult.Waited(WaitOutcome.Found(saved))) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("Found push button \"Saved\" after 1.2s\n", result.stdout)
    }

    @Test
    fun `prints the protocol result and the elapsed time as json`() {
        writePortFile(home, notes)

        val result = run(listOf("wait", "--idle", "--json")) { answered(CommandResult.Waited(WaitOutcome.Idle)) }

        assertEquals("{\"kind\":\"waited\",\"outcome\":{\"kind\":\"idle\"},\"elapsedMs\":1234}\n", result.stdout)
    }

    @Test
    fun `sends the condition, window and durations`() {
        writePortFile(home, notes)
        val arguments =
            listOf("wait", "--tag", "spinner", "--gone", "-w", "Editor", "--timeout", "30s", "--poll", "50ms")

        run(arguments) { answered(CommandResult.Waited(WaitOutcome.Gone)) }

        val gone = WaitCondition.Gone(TapTarget.ByTag("spinner", index = null))
        val expected = Command.Wait(gone, WindowSelector.ByTitle("Editor"), 30_000, pollMs = 50, quietForMs = 300)
        assertEquals(listOf(expected), sentWaits)
    }

    @Test
    fun `prints the closest names on timeout and exits one`() {
        writePortFile(home, notes)
        val timeout = AgentError.Timeout("Timed out after 10.0s", listOf("Save", "Saving"), isWaitExpired = true)

        val result = run(listOf("wait", "Saved")) { failed(timeout) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val expected = "Gave up after 10s waiting for \"Saved\" in Notes (pid 101). Closest: \"Save\", \"Saving\"\n"
        assertEquals(expected, result.stderr)
    }

    @Test
    fun `says what kept the app busy when an idle wait times out`() {
        writePortFile(home, notes)
        val busy = "Something keeps recomposing or animating"
        val timeout = AgentError.Timeout("Timed out after 1.0s", busy = busy, isWaitExpired = true)

        val result = run(listOf("wait", "--idle", "--timeout", "1s")) { failed(timeout) }

        val expected =
            "Gave up after 1s waiting for Notes (pid 101) to go idle: something keeps recomposing or animating\n"
        assertEquals(expected, result.stderr)
    }

    @Test
    fun `passes the agent's reason through when a timeout is not the wait expiring`() {
        writePortFile(home, notes)
        val slotsFull = AgentError.Timeout("The agent is already serving 2 waits")

        val result = run(listOf("wait", "Saved", "--timeout", "0")) { failed(slotsFull) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals("Notes (pid 101) did not finish in time: The agent is already serving 2 waits\n", result.stderr)
    }

    @Test
    fun `names the missing element when a change has nothing to watch`() {
        writePortFile(home, notes)

        val result = run(listOf("wait", "Count", "--changes")) { failed(AgentError.NotFound(listOf("Count: 0"))) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals("No element \"Count\" in Notes (pid 101). Closest: \"Count: 0\"\n", result.stderr)
    }

    @Test
    fun `says the agent is too old when it lacks wait`() {
        writePortFile(home, notes)
        agentInfo = CommandResult.InfoResult("0.1.0", windowCount = 1, commands = SLICE_ONE_COMMANDS)

        val result = run(listOf("wait", "Saved")) { answered(CommandResult.Waited(WaitOutcome.Gone)) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        val expected =
            "The agent in Notes (pid 101) is older and doesn't support wait; relaunch it with cdb launch\n"
        assertEquals(expected, result.stderr)
        assertEquals(emptyList<Command.Wait>(), sentWaits)
    }

    @Test
    fun `exits three naming the app when the connection drops mid-wait`() {
        writePortFile(home, notes)

        val result = run(listOf("wait", "Saved")) { ClientResult.Unreachable("the agent closed the connection") }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertTrue(result.stderr.startsWith("Could not reach Notes (pid 101): "), "Stderr: ${result.stderr}")
    }

    @Test
    fun `prints no progress when stderr is not a terminal`() {
        writePortFile(home, notes)

        val result = run(listOf("wait", "Saved")) { answered(CommandResult.Waited(WaitOutcome.Found(saved))) }

        assertEquals("", result.stderr)
    }

    @Test
    fun `exits two when a selector is given with idle`() {
        val result = run(listOf("wait", "Saved", "--idle")) { answered(CommandResult.Waited(WaitOutcome.Idle)) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitRefusalText.idleTakesNoSelector(WAIT_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when gone and changes are both given`() {
        val result = run(listOf("wait", "Saved", "--gone", "--changes")) { answered(waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitRefusalText.oneCondition(WAIT_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when neither a selector nor idle is given`() {
        val result = run(listOf("wait")) { answered(waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitRefusalText.needsOneTarget(WAIT_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when a duration is invalid`() {
        val result = run(listOf("wait", "Saved", "--timeout", "soon")) { answered(waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("\"soon\" is not a duration"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when an index is given with gone`() {
        val result = run(listOf("wait", "Saved", "--gone", "--index", "1")) { answered(waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitRefusalText.goneTakesNoIndex(WAIT_FLAGS)), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command.Wait>(), sentWaits)
    }

    @Test
    fun `exits two when the poll is shorter than a millisecond`() {
        val result = run(listOf("wait", "Saved", "--poll", "0")) { answered(waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitText.pollTooShort(SHORTEST_WAIT_POLL_MS)), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command.Wait>(), sentWaits)
    }

    @Test
    fun `waits for a numbered element to go`() {
        rememberTwelveMarks()

        run(listOf("wait", "--mark", "12", "--gone")) { answered(waitedGone()) }

        val gone = WaitCondition.Gone(TapTarget.ByMark(12, SAVE_ELEMENT))
        assertEquals(listOf(Command.Wait(gone, window = null, 10_000, pollMs = 100, quietForMs = 300)), sentWaits)
    }

    @Test
    fun `names a numbered element when it gives up`() {
        rememberTwelveMarks()
        val timeout = AgentError.Timeout("Timed out after 10.0s", isWaitExpired = true)

        val result = run(listOf("wait", "--mark", "12", "--gone")) { failed(timeout) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val expected =
            "Gave up after 10s waiting for element 12 (push button \"Save\") to disappear from Notes (pid 101).\n"
        assertEquals(expected, result.stderr)
    }

    @Test
    fun `refuses a number with idle`() {
        rememberTwelveMarks()

        val result = run(listOf("wait", "--mark", "12", "--idle")) { answered(waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitRefusalText.idleTakesNoSelector(WAIT_FLAGS)), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command.Wait>(), sentWaits)
    }

    @Test
    fun `exits three when the agent has no numbers`() {
        writePortFile(home, notes)
        marks.save(notes, TWELVE_MARKS)

        val result = run(listOf("wait", "--mark", "12")) { answered(waitedGone()) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        val refusal = "The agent in Notes (pid 101) is older and doesn't support --mark; relaunch it with cdb launch\n"
        assertEquals(refusal, result.stderr)
        assertEquals(emptyList<Command.Wait>(), sentWaits)
    }

    private fun rememberTwelveMarks() {
        writePortFile(home, notes)
        marks.save(notes, TWELVE_MARKS)
        agentInfo = waitingInfo.copy(features = listOf(FEATURE_SELECTOR_MARK))
    }

    private fun run(
        arguments: List<String>,
        answerWait: () -> ClientResult,
    ) = CdbCommand()
        .subcommands(WaitCommand(fakeRunner(answerWait), WaitEnvironment({ nowMs }, isStderrTerminal = false)))
        .let { command ->
            command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
        }

    private fun fakeRunner(answerWait: () -> ClientResult) =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, marks)) { _, command, _ ->
            when (command) {
                is Command.Wait -> {
                    sentWaits.add(command)
                    nowMs += WAIT_MILLIS
                    answerWait()
                }

                else -> {
                    answered(agentInfo)
                }
            }
        }

    private fun waitedGone() = CommandResult.Waited(WaitOutcome.Gone)

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))

    private fun failed(error: AgentError) = ClientResult.Answered(Response.Outcome.Failure(error))
}
