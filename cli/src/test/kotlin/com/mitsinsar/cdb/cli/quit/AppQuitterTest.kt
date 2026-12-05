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
import com.mitsinsar.cdb.protocol.request.COMMAND_WINDOWS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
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
    private val info =
        CommandResult.InfoResult(
            "0.1.0",
            windowCount = 1,
            commands =
                SLICE_ONE_COMMANDS + COMMAND_QUIT + COMMAND_WINDOWS,
        )
    private val waits = mutableListOf<Pair<Long, Long>>()
    private val removed = mutableListOf<PortFile>()
    private var quitAnswer: ClientResult = answered(CommandResult.QuitRequested(closedWindows = 1))
    private var agentInfo = info
    private var nowMs = 0L
    private var exitAtMs: Long? = 0L
    private var windowsAnswer: () -> ClientResult = { windowList(count = 1) }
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
        exitAtMs = null

        val outcome = quitter().quit(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.StillRunning(app, TIMEOUT_MS), outcome)
        assertEquals(TIMEOUT_MS, waits.sumOf { wait -> wait.second })
    }

    @Test
    fun `reports kept running a second after the windows are gone`() {
        exitAtMs = null
        windowsAnswer = { windowList(count = 0) }

        val outcome = quitter().quit(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.KeptRunning(app, closedWindows = 1), outcome)
        assertEquals(1_250L, nowMs)
    }

    @Test
    fun `keeps waiting while a window shows`() {
        exitAtMs = 5_000L

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), quitter().quit(null, TIMEOUT_MS))
        assertEquals(5_000L, nowMs)
    }

    @Test
    fun `resets when a window reappears`() {
        exitAtMs = 2_000L
        windowsAnswer = { windowList(count = if (nowMs == 1_000L) 1 else 0) }

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), quitter().quit(null, TIMEOUT_MS))
    }

    @Test
    fun `reports quit when the process exits`() {
        exitAtMs = 500L
        windowsAnswer = { windowList(count = 0) }

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), quitter().quit(null, TIMEOUT_MS))
    }

    @Test
    fun `keeps waiting for the exit when the agent stops answering`() {
        exitAtMs = 3_000L
        windowsAnswer = { ClientResult.Unreachable("the agent closed the connection") }

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), quitter().quit(null, TIMEOUT_MS))
        assertEquals(3_000L, nowMs)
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
                awaitExit = ::awaitExit,
                clock = { nowMs },
                removeStale = { portFile -> removed += portFile },
                isPortFilePresent = { isPortFileLeft },
                reportWaiting = {},
            )
        return AppQuitter(tools)
    }

    private fun awaitExit(
        pid: Long,
        waitMs: Long,
    ): Boolean {
        waits += pid to waitMs
        nowMs += waitMs
        return exitAtMs?.let { atMs -> nowMs >= atMs } ?: false
    }

    private fun windowList(count: Int): ClientResult = answered(CommandResult.WindowList(List(count, ::window)))

    private fun window(index: Int): WindowInfo =
        WindowInfo(index, "Main", WindowKind.FRAME, Bounds(0.0, 0.0, 100.0, 100.0), 1.0, emptyList(), null)

    private fun answer(command: Command): ClientResult =
        when (command) {
            Command.Info -> answered(agentInfo)
            Command.Quit -> quitAnswer
            Command.ListWindows -> windowsAnswer()
            else -> error("Unexpected command $command")
        }

    private fun answered(result: CommandResult): ClientResult = ClientResult.Answered(Response.Outcome.Success(result))
}
