package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_WINDOW
import com.mitsinsar.cdb.protocol.request.COMMAND_WINDOWS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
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
