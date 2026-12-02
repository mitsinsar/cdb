package dev.cdb.cli.step

import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.dump.sampleNode
import dev.cdb.cli.gesture.GESTURE_INFO
import dev.cdb.cli.gesture.answered
import dev.cdb.cli.gesture.failed
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.request.COMMAND_TYPE
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject.ELEMENT
import java.nio.file.Path

internal const val MISSPELLED_SAVE = "Sav"
internal const val NAMED_AFTER_TEXT_START = "shown-"
internal const val UNKNOWN_TEXT_START = "unknown-"
internal const val TAPPED_SAVE = "Tapped push button \"Save\" at 60.25,40\n"
private const val TYPED_CHARACTER_COUNT = 15
private val TAP_AND_TYPE_INFO = GESTURE_INFO.copy(commands = GESTURE_INFO.commands + COMMAND_TYPE)

internal data class SentCommand(
    val app: String,
    val command: Command,
)

internal class FakeStepAgent(
    private val home: Path,
) {
    private val received = mutableListOf<SentCommand>()

    val sent: List<SentCommand> get() = received.toList()

    fun runner(): CommandRunner =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { app, command, _ ->
            if (command !is Command.Info) received += SentCommand(app.name, command)
            answerTo(command)
        }

    private fun answerTo(command: Command): ClientResult =
        when (command) {
            is Command.Tap -> tapAnswer(command)
            is Command.Type -> answered(CommandResult.Typed(sampleNode(name = "Password"), TYPED_CHARACTER_COUNT))
            else -> answered(TAP_AND_TYPE_INFO)
        }

    private fun tapAnswer(command: Command.Tap): ClientResult {
        val text = (command.target as? TapTarget.ByText)?.text.orEmpty()
        if (text == MISSPELLED_SAVE) return failed(AgentError.NotFound(listOf("Save"), ELEMENT))
        if (text.startsWith(UNKNOWN_TEXT_START)) return failed(AgentError.NotFound(listOf(text), ELEMENT))
        if (text.startsWith(NAMED_AFTER_TEXT_START)) return answered(CommandResult.Tapped(sampleNode(name = text)))
        return answered(CommandResult.Tapped(sampleNode(name = "Save")))
    }
}
