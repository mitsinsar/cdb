package dev.cdb.cli.input

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.InputText
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

// Only the long form, so a text such as -hunter2 is refused as an option instead of printing help.
private const val HELP_OPTION = "--help"

internal class TypeCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "type") {
    // Clikt would read a text starting with @ as a file of arguments, so "@team" could not be typed.
    init {
        context {
            localization = TypedTextLocalization
            readArgumentFile = null
            helpOptionNames = setOf(HELP_OPTION)
        }
    }

    // Optional so that a text that looks like an option fails alone, in the message this command's localization hides.
    private val text by argument(help = InputText.TYPE_TEXT_HELP).optional()
    private val targetOptions by InputTargetOptions(INTO_FLAGS)
    private val isClear by option("--clear", help = InputText.CLEAR_OPTION_HELP).flag()
    private val window by windowOption()

    override fun help(context: Context): String = InputText.TYPE_HELP

    override fun helpEpilog(context: Context): String = InputText.TYPE_EXAMPLE

    override fun run() {
        val type = Command.Type(requestedText(), targetOrUsageError(targetOptions.choice()), window, isClear)
        val answer = answerOrExit<CommandResult.Typed>(runner.runIfSupported(options.app, type))
        echo(render(answer.result))
    }

    private fun requestedText(): String {
        val given = text
        if (given.isNullOrEmpty()) throw UsageError(InputText.NEEDS_TEXT).apply { context = currentContext }
        return given
    }

    private fun render(result: CommandResult.Typed): String {
        if (options.json) return CommandResultCodec.encode(result)
        return typedText(result)
    }
}
