package dev.cdb.cli.gesture

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.allAliveAppDirectory
import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.cli.samplePortFile
import dev.cdb.cli.writePortFile
import dev.cdb.protocol.request.COMMAND_DOUBLE_TAP
import dev.cdb.protocol.request.COMMAND_DRAG
import dev.cdb.protocol.request.COMMAND_HOVER
import dev.cdb.protocol.request.COMMAND_LONG_PRESS
import dev.cdb.protocol.request.COMMAND_RIGHT_CLICK
import dev.cdb.protocol.request.COMMAND_SCROLL
import dev.cdb.protocol.request.COMMAND_SCROLL_UNTIL
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import java.nio.file.Path

internal val GESTURE_INFO =
    CommandResult.InfoResult(
        "0.4.0",
        windowCount = 1,
        SLICE_ONE_COMMANDS +
            listOf(
                COMMAND_DOUBLE_TAP,
                COMMAND_RIGHT_CLICK,
                COMMAND_HOVER,
                COMMAND_LONG_PRESS,
                COMMAND_SCROLL,
                COMMAND_SCROLL_UNTIL,
                COMMAND_DRAG,
            ),
    )

internal data class GestureRun(
    val result: CliktCommandTestResult,
    val sent: List<Command>,
)

internal class GestureCommandHarness(
    private val home: Path,
    private val newCommand: (CommandRunner) -> CliktCommand,
    private val info: CommandResult.InfoResult = GESTURE_INFO,
) {
    fun run(
        arguments: List<String>,
        answer: (Command) -> ClientResult,
    ): GestureRun {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val sent = mutableListOf<Command>()
        val directory = allAliveAppDirectory(home)
        val runner =
            CommandRunner(
                RunnerSetup(directory, CLI_FLAG_NAMES, MemoryMarkStore()),
            ) { _, command, _ -> answerOf(command, answer, sent) }
        val command = CdbCommand().subcommands(newCommand(runner))
        val result = command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
        return GestureRun(result, sent)
    }

    private fun answerOf(
        command: Command,
        answer: (Command) -> ClientResult,
        sent: MutableList<Command>,
    ): ClientResult {
        if (command == Command.Info) return answered(info)
        sent.add(command)
        return answer(command)
    }
}

internal fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))

internal fun failed(error: AgentError) = ClientResult.Answered(Response.Outcome.Failure(error))
