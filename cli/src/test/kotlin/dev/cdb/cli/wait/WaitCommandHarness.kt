package dev.cdb.cli.wait

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.dump.sampleNode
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
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.response.WaitOutcome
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
