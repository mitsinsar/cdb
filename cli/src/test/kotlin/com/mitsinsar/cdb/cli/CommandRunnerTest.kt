package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.marks.Mark
import com.mitsinsar.cdb.cli.marks.MarkSet
import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selection.DiagnosisLine
import com.mitsinsar.cdb.cli.selection.START_AN_APP
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.connection.ConnectionText
import com.mitsinsar.cdb.client.connection.REQUEST_TIMEOUT_MS
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.DiscoveryText
import com.mitsinsar.cdb.client.discovery.SweptApps
import com.mitsinsar.cdb.client.ignoreWarning
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_INFO
import com.mitsinsar.cdb.protocol.request.COMMAND_WAIT
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_ROLE
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.LONGEST_STEP_SETTLE_MS
import com.mitsinsar.cdb.protocol.request.MAX_TYPED_UNITS_PER_STEP
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.request.wireName
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class CommandRunnerTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")
    private val info = CommandResult.InfoResult("0.1.0", windowCount = 1)
    private val saveElement = MarkedElement("push button", "Save", null, 0, Bounds(0.0, 295.0, 101.0, 36.0))

    @Test
    fun `sends the command to the only running app`() {
        writePortFile(home, notes)
        val sentTo = mutableListOf<PortFile>()

        val outcome = runner { app, _ -> answered(info).also { sentTo.add(app) } }.run(null, Command.Info)

        assertEquals(RunOutcome.Succeeded(notes, info), outcome)
        assertEquals(listOf(notes), sentTo)
    }

    @Test
    fun `fails with exit three and the cdb home when no app is running`() {
        val failure = failureOf(runner { _, _ -> answered(info) }.run(null, Command.Info))

        assertEquals(ExitCode.NO_APP, failure.exitCode)
        assertEquals(DiscoveryText.noAppRunning(home), failure.message)
    }

    @Test
    fun `prints nothing extra when an app is found`() {
        writePortFile(home, notes)
        val diagnosed = mutableListOf<SweptApps>()

        val outcome = runnerDiagnosingInto(diagnosed).run(null, Command.Info)

        assertEquals(RunOutcome.Succeeded(notes, info), outcome)
        assertEquals(emptyList<SweptApps>(), diagnosed)
    }

    @Test
    fun `does not diagnose when no app matches`() {
        writePortFile(home, notes)
        val diagnosed = mutableListOf<SweptApps>()

        val failure = failureOf(runnerDiagnosingInto(diagnosed).run("Calendar", Command.Info))

        assertEquals(emptyList<DiagnosisLine>(), failure.diagnosis.lines)
        assertEquals(emptyList<SweptApps>(), diagnosed)
    }

    @Test
    fun `adds the diagnosis of the removed port files when no app is running`() {
        writePortFile(home, notes)
        val directory = AppDirectory(home, isAlive = { false }, warn = ignoreWarning)
        val diagnosed = mutableListOf<SweptApps>()

        val failure = failureOf(runnerDiagnosingInto(diagnosed, directory).run(null, Command.Info))

        assertEquals(listOf(START_AN_APP), failure.diagnosis.lines)
        assertEquals(listOf(SweptApps(emptyList(), removedCount = 1)), diagnosed)
    }

    @Test
    fun `fails with exit three and lists running apps when no app matches`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val failure = failureOf(runner { _, _ -> answered(info) }.run("Calendar", Command.Info))

        assertEquals(ExitCode.NO_APP, failure.exitCode)
        val expected =
            "No running app is named \"Calendar\" or has that pid. Running: Notes (pid 101), Mail (pid 202). " +
                "Pick one with -a <name or pid>."
        assertEquals(expected, failure.message)
    }

    @Test
    fun `fails with exit three and asks for an app when several are running`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val failure = failureOf(runner { _, _ -> answered(info) }.run(null, Command.Info))

        assertEquals(ExitCode.NO_APP, failure.exitCode)
        val expected = "Several apps are running: Notes (pid 101), Mail (pid 202). Pick one with -a <name or pid>."
        assertEquals(expected, failure.message)
    }

    @Test
    fun `fails with exit three naming the app when it cannot be reached`() {
        writePortFile(home, notes)

        val failure = failureOf(runner { _, _ -> ClientResult.Refused("Connection refused") }.run(null, Command.Info))

        assertEquals(ExitCode.NO_APP, failure.exitCode)
        val expected =
            "Could not reach Notes (pid 101): Connection refused. " +
                "Check that the app is still running; cdb devices lists the apps that answer."
        assertEquals(expected, failure.message)
    }

    @Test
    fun `marks the command whose answer was lost`() {
        writePortFile(home, notes)

        val outcome =
            runner { _, _ ->
                ClientResult.Unreachable(
                    ConnectionText.CONNECTION_CLOSED,
                )
            }.run(null, Command.Info)

        assertEquals(LostAnswer(notes, Command.Info), (outcome as RunOutcome.Failed).lostAnswer)
    }

    @Test
    fun `marks no lost answer when the connection is refused`() {
        writePortFile(home, notes)

        val outcome = runner { _, _ -> ClientResult.Refused("Connection refused") }.run(null, Command.Info)

        assertEquals(null, (outcome as RunOutcome.Failed).lostAnswer)
    }

    @Test
    fun `fails with the error exit code and the agent message when the agent fails`() {
        writePortFile(home, notes)
        val internal = Response.Outcome.Failure(AgentError.Internal("IllegalStateException: boom"))

        val failure = failureOf(runner { _, _ -> ClientResult.Answered(internal) }.run(null, Command.Info))

        assertEquals(ExitCode.AGENT_ERROR, failure.exitCode)
        assertEquals("The cdb agent in Notes (pid 101) failed: IllegalStateException: boom", failure.message)
    }

    @Test
    fun `fails with exit one and the agent message when the agent times out`() {
        writePortFile(home, notes)
        val timeout = Response.Outcome.Failure(AgentError.Timeout("The UI thread did not answer within 5000 ms"))

        val failure = failureOf(runner { _, _ -> ClientResult.Answered(timeout) }.run(null, Command.Info))

        assertEquals(ExitCode.CHECK_FAILED, failure.exitCode)
        val expected = "Notes (pid 101) did not finish in time: The UI thread did not answer within 5000 ms"
        assertEquals(expected, failure.message)
    }

    @Test
    fun `fails with exit three when the agent refuses the token`() {
        val failure = failureOfAgentError(AgentError.Unauthorized, Command.Info)

        assertEquals(ExitCode.NO_APP, failure.exitCode)
        val expected = "Notes (pid 101) refused the token from its port file. Restart the app so it writes a new one."
        assertEquals(expected, failure.message)
    }

    @Test
    fun `fails with exit three when the agent speaks another protocol version`() {
        val failure = failureOfAgentError(AgentError.UnsupportedVersion(supported = 99), Command.Info)

        assertEquals(ExitCode.NO_APP, failure.exitCode)
        val expected =
            "Notes (pid 101) speaks protocol version 99, but this cdb speaks version ${ProtocolVersion.CURRENT}. " +
                "Use a cdb that matches the agent in the app."
        assertEquals(expected, failure.message)
    }

    @Test
    fun `fails with exit two when the agent rejects the request`() {
        val failure = failureOfAgentError(AgentError.BadRequest("index must not be negative"), Command.Info)

        assertEquals(ExitCode.BAD_USAGE, failure.exitCode)
        assertEquals("Notes (pid 101) rejected the request: index must not be negative", failure.message)
    }

    @Test
    fun `names the missing window index and the showing titles when no window has that index`() {
        val notFound = AgentError.NotFound(closest = listOf("Main"), subject = MissingSubject.WINDOW)

        val failure = failureOfAgentError(notFound, Command.Dump(WindowSelector.ByIndex(3)))

        assertEquals(ExitCode.CHECK_FAILED, failure.exitCode)
        assertEquals("No window with index 3 in Notes (pid 101). Closest: \"Main\"", failure.message)
    }

    @Test
    fun `says no window is showing when no window was asked for and none is found`() {
        val windowMiss = AgentError.NotFound(closest = emptyList(), subject = MissingSubject.WINDOW)

        val failure = failureOfAgentError(windowMiss, Command.Dump(window = null))

        assertEquals(ExitCode.CHECK_FAILED, failure.exitCode)
        assertEquals("No window of Notes (pid 101) is showing.", failure.message)
    }

    @Test
    fun `names the missing window when a tap misses its window`() {
        val windowMiss = AgentError.NotFound(closest = listOf("Settings"), subject = MissingSubject.WINDOW)
        val tap =
            Command.Tap(
                TapTarget.ByText("Save", TextMatch.EXACT, index = null),
                WindowSelector.ByTitle("Setings"),
            )

        val failure = failureOfAgentError(windowMiss, tap)

        assertEquals(ExitCode.CHECK_FAILED, failure.exitCode)
        assertEquals("No window \"Setings\" in Notes (pid 101). Closest: \"Settings\"", failure.message)
    }

    @Test
    fun `says no element matches when a dump miss names an element`() {
        val elementMiss = AgentError.NotFound(closest = emptyList(), subject = MissingSubject.ELEMENT)

        val failure = failureOfAgentError(elementMiss, Command.Dump(WindowSelector.ByTitle("Main")))

        assertEquals(ExitCode.CHECK_FAILED, failure.exitCode)
        assertEquals("No element matches in Notes (pid 101).", failure.message)
    }

    @Test
    fun `refuses --role for an agent without the feature`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()
        val roleTap = Command.Tap(TapTarget.ByRole("button", index = null), window = null)

        val outcome = runner { _, command -> answered(info).also { sent.add(command) } }.run(null, roleTap)

        val failure = failureOf(outcome)
        assertEquals(ExitCode.NO_APP, failure.exitCode)
        val expected = "The agent in Notes (pid 101) is older and doesn't support --role; relaunch it with cdb launch"
        assertEquals(expected, failure.message)
        assertEquals(listOf<Command>(Command.Info), sent)
    }

    @Test
    fun `sends a role tap when the agent lists the feature`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()
        val roleTap = Command.Tap(TapTarget.ByRole("button", index = null), window = null)
        val roleInfo = info.copy(features = listOf(FEATURE_SELECTOR_ROLE))
        val answers = mapOf(Command.Info to roleInfo, roleTap to CommandResult.Tapped(null))

        runner { _, command -> answered(answers.getValue(command)).also { sent.add(command) } }.run(null, roleTap)

        assertEquals(listOf(Command.Info, roleTap), sent)
    }

    @Test
    fun `sends tap directly when no feature is needed`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()
        val tap = Command.Tap(TapTarget.ByText("Save", TextMatch.EXACT, index = null), window = null)

        runner { _, command -> answered(CommandResult.Tapped(null)).also { sent.add(command) } }.run(null, tap)

        assertEquals(listOf<Command>(tap), sent)
    }

    @Test
    fun `reads a wait answer for fifteen seconds past the wait's timeout`() {
        writePortFile(home, notes)
        val readTimeouts = mutableMapOf<String, Long>()
        val waitingInfo = info.copy(commands = SLICE_ONE_COMMANDS + COMMAND_WAIT)
        val recordingRunner =
            CommandRunner(
                RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
            ) { _, command, readTimeoutMs ->
                readTimeouts[command.wireName] = readTimeoutMs
                answered(waitingInfo)
            }

        recordingRunner.runIfSupported(null, Command.Wait(WaitCondition.Idle, null, 30_000, 100, 300))

        val expected = mapOf(COMMAND_INFO to REQUEST_TIMEOUT_MS, COMMAND_WAIT to 45_000L)
        assertEquals(expected, readTimeouts)
    }

    @Test
    fun `reads a type answer for longer than its typing steps may take to settle`() {
        val type = Command.Type("a".repeat(LONG_TEXT_UNITS), target = null, window = null)

        val readTimeoutMs = readTimeoutSentFor(type)

        val typingSteps = (LONG_TEXT_UNITS + MAX_TYPED_UNITS_PER_STEP - 1) / MAX_TYPED_UNITS_PER_STEP
        val longestSettling = typingSteps * LONGEST_STEP_SETTLE_MS
        assertTrue(readTimeoutMs >= REQUEST_TIMEOUT_MS + longestSettling, "Read timeout: $readTimeoutMs ms")
    }

    @Test
    fun `reads a key answer for longer than its presses may take to settle`() {
        val key = Command.Key(List(MANY_PRESSES) { KeyPress(KeyName.DOWN) }, target = null, window = null)

        val readTimeoutMs = readTimeoutSentFor(key)

        val longestSettling = MANY_PRESSES * LONGEST_STEP_SETTLE_MS
        assertTrue(readTimeoutMs >= REQUEST_TIMEOUT_MS + longestSettling, "Read timeout: $readTimeoutMs ms")
    }

    @Test
    fun `reads longer when typing first clicks a target and clears it`() {
        val plain = Command.Type("a", target = null, window = null)
        val target = TapTarget.ByText("Search", TextMatch.EXACT, index = null)

        val extraMs = readTimeoutSentFor(plain.copy(target = target, clear = true)) - readTimeoutSentFor(plain)

        assertTrue(extraMs >= CLICK_AND_CLEAR_STEPS * LONGEST_STEP_SETTLE_MS, "Extra read time: $extraMs ms")
    }

    @Test
    fun `sends a drafted command to the selected app`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()
        val tap = Command.Tap(TapTarget.ByText("Save", TextMatch.EXACT, index = null), window = null)

        val outcome =
            runner { _, command -> answered(CommandResult.Tapped(null)).also { sent.add(command) } }
                .run(null, CommandDraft { DraftOutcome.Ready(tap) })

        assertEquals(RunOutcome.Succeeded(notes, CommandResult.Tapped(null)), outcome)
        assertEquals(listOf<Command>(tap), sent)
    }

    @Test
    fun `checks the mark feature before sending a drafted mark`() {
        writePortFile(home, notes)
        val marks = MemoryMarkStore()
        marks.save(notes, MarkSet(0, listOf(Mark(1, saveElement))))
        val sent = mutableListOf<Command>()
        val draft = draftWith(TargetDraft.Numbered(1)) { target -> Command.Tap(target, window = null) }

        val outcome = runner(marks) { _, command -> answered(info).also { sent.add(command) } }.run(null, draft)

        assertEquals(ExitCode.NO_APP, failureOf(outcome).exitCode)
        assertEquals(listOf<Command>(Command.Info), sent)
    }

    @Test
    fun `fails without sending when the draft is refused`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()
        val failure = CommandFailure(ExitCode.BAD_USAGE, "No numbers")

        val outcome =
            runner { _, command -> answered(info).also { sent.add(command) } }
                .run(null, CommandDraft { DraftOutcome.Refused(failure) })

        assertEquals(RunOutcome.Failed(failure), outcome)
        assertEquals(emptyList<Command>(), sent)
    }

    private fun readTimeoutSentFor(command: Command): Long {
        writePortFile(home, notes)
        var sentTimeoutMs = 0L
        val recordingRunner =
            CommandRunner(
                RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
            ) { _, _, readTimeoutMs ->
                sentTimeoutMs = readTimeoutMs
                answered(info)
            }
        recordingRunner.run(null, command)
        return sentTimeoutMs
    }

    private fun failureOfAgentError(
        error: AgentError,
        command: Command,
    ): CommandFailure {
        writePortFile(home, notes)
        val answer = ClientResult.Answered(Response.Outcome.Failure(error))
        return failureOf(runner { _, _ -> answer }.run(null, command))
    }

    private fun runner(
        marks: MarkStore = MemoryMarkStore(),
        send: (PortFile, Command) -> ClientResult,
    ) = CommandRunner(
        RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, marks),
    ) { app, command, _ -> send(app, command) }

    private fun runnerDiagnosingInto(
        diagnosed: MutableList<SweptApps>,
        directory: AppDirectory = allAliveAppDirectory(home),
    ): CommandRunner {
        val setup =
            RunnerSetup(directory, CLI_FLAG_NAMES, MemoryMarkStore()) { swept ->
                diagnosed.add(swept)
                listOf(START_AN_APP)
            }
        return CommandRunner(setup) { _, _, _ -> answered(info) }
    }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))

    private fun failureOf(outcome: RunOutcome): CommandFailure = (outcome as RunOutcome.Failed).failure
}

private const val LONG_TEXT_UNITS = 2_000
private const val MANY_PRESSES = 24
private const val CLICK_AND_CLEAR_STEPS = 3
