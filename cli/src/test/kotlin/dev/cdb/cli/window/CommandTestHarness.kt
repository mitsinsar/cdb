package dev.cdb.cli.window

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.protocol.request.COMMAND_WINDOW
import dev.cdb.protocol.request.COMMAND_WINDOWS
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import java.nio.file.Path

internal val WINDOW_INFO =
    CommandResult.InfoResult("0.8.0", windowCount = 1, SLICE_ONE_COMMANDS + listOf(COMMAND_WINDOWS, COMMAND_WINDOW))

internal val SAMPLE_APP = samplePortFile(pid = 4812, name = "SampleAppKt")

internal data class CommandTestRun(
    val result: CliktCommandTestResult,
    val sent: List<Command>,
)

internal class CommandTestHarness(
    private val home: Path,
    private val newCommands: (CommandRunner) -> List<CliktCommand>,
) {
    var info: CommandResult.InfoResult = WINDOW_INFO

    fun run(
        arguments: List<String>,
        answer: (Command) -> ClientResult,
    ): CommandTestRun {
        writePortFile(home, SAMPLE_APP)
        val sent = mutableListOf<Command>()
        val runner =
            CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { _, command, _ ->
                if (command == Command.Info) return@CommandRunner answered(info)
                sent.add(command)
                answer(command)
            }
        val root = CdbCommand().subcommands(newCommands(runner))
        val result = root.test(arguments) { argv -> root.parseWithExitCodes(argv) }
        return CommandTestRun(result, sent)
    }
}

internal fun answered(result: CommandResult): ClientResult = ClientResult.Answered(Response.Outcome.Success(result))

internal fun failed(error: AgentError): ClientResult = ClientResult.Answered(Response.Outcome.Failure(error))
