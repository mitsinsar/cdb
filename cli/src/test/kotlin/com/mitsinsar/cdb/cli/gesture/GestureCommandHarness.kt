package com.mitsinsar.cdb.cli.gesture

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.Mark
import com.mitsinsar.cdb.cli.marks.MarkSet
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.cli.progress.WaitEnvironment
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_DOUBLE_TAP
import com.mitsinsar.cdb.protocol.request.COMMAND_DRAG
import com.mitsinsar.cdb.protocol.request.COMMAND_HOVER
import com.mitsinsar.cdb.protocol.request.COMMAND_LONG_PRESS
import com.mitsinsar.cdb.protocol.request.COMMAND_RIGHT_CLICK
import com.mitsinsar.cdb.protocol.request.COMMAND_SCROLL
import com.mitsinsar.cdb.protocol.request.COMMAND_SCROLL_TO
import com.mitsinsar.cdb.protocol.request.COMMAND_SCROLL_UNTIL
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.FEATURE_TARGET_WAIT
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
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
                COMMAND_SCROLL_TO,
                COMMAND_SCROLL_UNTIL,
                COMMAND_DRAG,
            ),
        features = listOf(FEATURE_TARGET_WAIT),
    )

internal val NO_PROGRESS = WaitEnvironment({ 0L }, isStderrTerminal = false)

internal val MARK_INFO = GESTURE_INFO.copy(features = listOf(FEATURE_SELECTOR_MARK))

internal val SAVE_ELEMENT = MarkedElement("push button", "Save", null, 0, Bounds(0.0, 295.0, 101.0, 36.0))

internal val TWELVE_MARKS =
    MarkSet(0, (1..11).map { number -> Mark(number, SAVE_ELEMENT.copy(name = "Row $number")) } + Mark(12, SAVE_ELEMENT))

internal data class GestureRun(
    val result: CliktCommandTestResult,
    val sent: List<Command>,
)

internal class GestureCommandHarness(
    private val home: Path,
    private val newCommand: (CommandRunner) -> CliktCommand,
    private val info: CommandResult.InfoResult = GESTURE_INFO,
) {
    private val app = samplePortFile(pid = 101, name = "Notes")
    private val marks = MemoryMarkStore()

    fun rememberMarks(set: MarkSet) {
        marks.save(app, set)
    }

    fun run(
        arguments: List<String>,
        answer: (Command) -> ClientResult,
    ): GestureRun {
        writePortFile(home, app)
        val sent = mutableListOf<Command>()
        val setup = RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, marks)
        val runner = CommandRunner(setup) { _, command, _ -> answerOf(command, answer, sent) }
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
