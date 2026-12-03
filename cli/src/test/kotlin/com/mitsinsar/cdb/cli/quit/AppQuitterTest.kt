package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_QUIT
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val TIMEOUT_MS = 10_000L

class AppQuitterTest {
    @TempDir
    lateinit var home: Path

    private val app = samplePortFile(pid = 4812L, name = "SampleAppKt")
    private val info = CommandResult.InfoResult("0.1.0", windowCount = 1, commands = SLICE_ONE_COMMANDS + COMMAND_QUIT)
    private val waits = mutableListOf<Pair<Long, Long>>()
    private val removed = mutableListOf<PortFile>()
    private var quitAnswer: ClientResult = answered(CommandResult.QuitRequested(closedWindows = 1))
    private var agentInfo = info
    private var hasExited = true
    private var isPortFileLeft = false

    @Test
    fun `quits an app that exits in time`() {
        val outcome = quitter().quit(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), outcome)
        assertEquals(emptyList<PortFile>(), removed)
    }

    @Test
    fun `reports an app that has no window`() {
        quitAnswer = answered(CommandResult.QuitRequested(closedWindows = 0))

        assertEquals(QuitOutcome.NoWindow(app), quitter().quit(null, TIMEOUT_MS))
        assertEquals(emptyList<Pair<Long, Long>>(), waits)
    }

    @Test
    fun `reports an app still running at the timeout`() {
        hasExited = false

        val outcome = quitter().quit(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.StillRunning(app, TIMEOUT_MS), outcome)
        assertEquals(listOf(app.pid to TIMEOUT_MS), waits)
    }

    @Test
    fun `counts a dropped connection as asked`() {
        quitAnswer = ClientResult.Unreachable("the agent closed the connection")

        assertEquals(QuitOutcome.Quit(app, closedWindows = null), quitter().quit(null, TIMEOUT_MS))
    }

    @Test
    fun `removes a port file left behind`() {
        isPortFileLeft = true

        quitter().quit(null, TIMEOUT_MS)

        assertEquals(listOf(app), removed)
    }

    @Test
    fun `fails for an agent too old for quit`() {
        agentInfo = info.copy(commands = SLICE_ONE_COMMANDS)

        val outcome = quitter().quit(null, TIMEOUT_MS) as QuitOutcome.Failed

        assertEquals(ExitCode.NO_APP, outcome.failure.exitCode)
        assertTrue(outcome.failure.message.contains(COMMAND_QUIT), outcome.failure.message)
    }

    @Test
    fun `fails when the app cannot be reached`() {
        agentInfo = info
        quitAnswer = ClientResult.Refused("connection refused")

        val outcome = quitter().quit(null, TIMEOUT_MS)

        assertEquals(ExitCode.NO_APP, (outcome as QuitOutcome.Failed).failure.exitCode)
    }

    private fun quitter(): AppQuitter {
        writePortFile(home, app)
        val runner =
            CommandRunner(
                RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
            ) { _, command, _ -> answer(command) }
        val tools =
            QuitTools(
                runner = runner,
                awaitExit = { pid, timeoutMs -> hasExited.also { waits += pid to timeoutMs } },
                removeStale = { portFile -> removed += portFile },
                isPortFilePresent = { isPortFileLeft },
                reportWaiting = {},
            )
        return AppQuitter(tools)
    }

    private fun answer(command: Command): ClientResult =
        when (command) {
            Command.Info -> answered(agentInfo)
            Command.Quit -> quitAnswer
            else -> error("Unexpected command $command")
        }

    private fun answered(result: CommandResult): ClientResult = ClientResult.Answered(Response.Outcome.Success(result))
}
