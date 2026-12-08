package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.kill.CheckedApp
import com.mitsinsar.cdb.cli.kill.KillReport
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.stop.StopMode
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.stop.StopResult
import com.mitsinsar.cdb.cli.stop.StoppedApp
import com.mitsinsar.cdb.cli.stop.VerifiedApp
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
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val quitCommands = SLICE_ONE_COMMANDS + COMMAND_QUIT + COMMAND_WINDOWS

abstract class QuitScenario {
    @TempDir
    lateinit var home: Path

    protected val app = samplePortFile(pid = 4812L, name = "SampleAppKt")
    protected val waits = mutableListOf<Pair<Long, Long>>()
    protected val removed = mutableListOf<PortFile>()
    protected val stopped = mutableListOf<PortFile>()
    private var stopResult: StopResult = StopResult.Graceful
    private var hasExitedBeforeStop = false
    protected var quitAnswer: ClientResult = answered(CommandResult.QuitRequested(closedWindows = 1))
    protected var agentInfo = CommandResult.InfoResult("0.1.0", windowCount = 1, commands = quitCommands)
    protected var nowMs = 0L
    protected var exitAtMs: Long? = 0L
    protected var windowsAnswer: (Long) -> ClientResult = { windowList(count = 1) }
    protected var isPortFileLeft = false
    protected var isInfoSlowAfterQuit = false
    private var hasAskedToQuit = false

    internal fun quitTools(): QuitTools {
        writePortFile(home, app)
        val runner =
            CommandRunner(
                RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
            ) { _, command, readTimeoutMs -> answer(command, readTimeoutMs) }
        return QuitTools(
            runner = runner,
            awaitExit = ::awaitExit,
            clock = { nowMs },
            removeStale = { portFile -> removed += portFile },
            isPortFilePresent = { isPortFileLeft },
            reportWaiting = {},
            stop = ::stop,
        )
    }

    internal fun quitSetup(): QuitSetup {
        val tools = quitTools()
        return QuitSetup(tools.runner, tools.awaitExit, tools.clock, isStderrTerminal = false, stop = tools.stop)
    }

    protected fun exitBeforeTheStop() {
        hasExitedBeforeStop = true
    }

    protected fun failTheStop() {
        stopResult = StopResult.StillRunning
    }

    protected fun windowList(count: Int): ClientResult = answered(CommandResult.WindowList(List(count, ::sampleWindow)))

    protected fun answered(result: CommandResult): ClientResult =
        ClientResult.Answered(Response.Outcome.Success(result))

    private fun stop(portFile: PortFile): KillReport {
        stopped += portFile
        val plan = StopPlan(StopMode.GRACEFUL_THEN_FORCED, 0L)
        if (hasExitedBeforeStop) return KillReport(listOf(CheckedApp.Gone(portFile)), emptyList(), plan)
        val verified = CheckedApp.Verified(VerifiedApp(portFile, ProcessHandle.current()))
        return KillReport(listOf(verified), listOf(StoppedApp(portFile, stopResult)), plan)
    }

    private fun awaitExit(
        pid: Long,
        waitMs: Long,
    ): Boolean {
        waits += pid to waitMs
        nowMs += waitMs
        return exitAtMs?.let { atMs -> nowMs >= atMs } ?: false
    }

    private fun answer(
        command: Command,
        readTimeoutMs: Long,
    ): ClientResult =
        when (command) {
            Command.Info -> infoAnswer(readTimeoutMs)
            Command.Quit -> quitAnswerAfterAsking()
            Command.ListWindows -> windowsAnswer(readTimeoutMs)
            else -> error("Unexpected command $command")
        }

    private fun infoAnswer(readTimeoutMs: Long): ClientResult {
        if (isInfoSlowAfterQuit && hasAskedToQuit) nowMs += readTimeoutMs
        return answered(agentInfo)
    }

    private fun quitAnswerAfterAsking(): ClientResult {
        hasAskedToQuit = true
        return quitAnswer
    }
}
