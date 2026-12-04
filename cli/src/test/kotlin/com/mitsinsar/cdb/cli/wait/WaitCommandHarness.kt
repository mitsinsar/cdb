package com.mitsinsar.cdb.cli.wait

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.cli.gesture.TWELVE_MARKS
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.cli.progress.WaitEnvironment
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_WAIT
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import java.nio.file.Path

internal const val WAIT_MILLIS = 1_234L

internal class WaitCommandHarness(
    private val home: Path,
) {
    val notes = samplePortFile(pid = 101, name = "Notes")
    val saved = sampleNode(name = "Saved")
    val waitingInfo = CommandResult.InfoResult("0.2.0", windowCount = 1, SLICE_ONE_COMMANDS + COMMAND_WAIT)
    val marks = MemoryMarkStore()
    var agentInfo = waitingInfo
    private val waits = mutableListOf<Command.Wait>()
    private var nowMs = 0L

    val sentWaits: List<Command.Wait> get() = waits.toList()

    fun rememberTwelveMarks() {
        writePortFile(home, notes)
        marks.save(notes, TWELVE_MARKS)
        agentInfo = waitingInfo.copy(features = listOf(FEATURE_SELECTOR_MARK))
    }

    fun run(
        arguments: List<String>,
        answerWait: () -> ClientResult,
    ): CliktCommandTestResult {
        val environment = WaitEnvironment({ nowMs }, isStderrTerminal = false)
        val command = CdbCommand().subcommands(WaitCommand(fakeRunner(answerWait), environment))
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }

    fun waitedGone() = CommandResult.Waited(WaitOutcome.Gone)

    fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))

    fun failed(error: AgentError) = ClientResult.Answered(Response.Outcome.Failure(error))

    private fun fakeRunner(answerWait: () -> ClientResult) =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, marks)) { _, command, _ ->
            if (command !is Command.Wait) return@CommandRunner answered(agentInfo)
            waits.add(command)
            nowMs += WAIT_MILLIS
            answerWait()
        }
}
