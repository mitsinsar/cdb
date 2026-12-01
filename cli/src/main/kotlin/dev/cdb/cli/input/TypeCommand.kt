package dev.cdb.cli.input

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.validate
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import dev.cdb.cli.AppCommand
import dev.cdb.cli.ClearText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.InputText
import dev.cdb.cli.draftWithOptional
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal class TypeCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "type") {
    init {
        keepTextOutOfErrors(InputText.EXTRA_ARGUMENT, InputText.UNKNOWN_OPTION)
    }

    private val text by argument(help = InputText.TYPE_TEXT_HELP).validate { value ->
        if (value.isEmpty() && !isClear) fail(ClearText.EMPTY_TEXT_WITHOUT_CLEAR)
    }
    private val targetOptions by InputTargetOptions(INTO_FLAGS)
    private val isClear by option("--clear", help = InputText.CLEAR_OPTION_HELP).flag()
    private val window by windowOption()

    override fun help(context: Context): String = InputText.TYPE_HELP

    override fun helpEpilog(context: Context): String = InputText.TYPE_EXAMPLE

    override fun run() {
        val target = draftOrUsageError(targetOptions.choice())
        val type = draftWithOptional(target) { resolved -> Command.Type(text, resolved, window, isClear) }
        val answer = answerOrExit<CommandResult.Typed>(runner.runIfSupported(options.app, type))
        echo(render(answer.result))
    }

    private fun render(result: CommandResult.Typed): String {
        if (options.json) return CommandResultCodec.encode(result)
        if (text.isEmpty()) return clearedText(result)
        return typedText(result)
    }
}
