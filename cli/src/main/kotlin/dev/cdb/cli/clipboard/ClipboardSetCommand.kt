package dev.cdb.cli.clipboard

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.validate
import dev.cdb.cli.AppCommand
import dev.cdb.cli.ClipboardText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.input.keepTextOutOfErrors
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal class ClipboardSetCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "set") {
    init {
        keepTextOutOfErrors(ClipboardText.EXTRA_ARGUMENT, ClipboardText.UNKNOWN_OPTION)
    }

    private val text by argument(help = ClipboardText.SET_TEXT_HELP).validate { value ->
        if (value.isEmpty()) fail(ClipboardText.EMPTY_TEXT)
    }

    override fun help(context: Context): String = ClipboardText.SET_HELP

    override fun helpEpilog(context: Context): String = ClipboardText.SET_EXAMPLE

    override fun run() {
        val outcome = runner.runIfSupported(options.app, Command.ClipboardSet(text))
        val answer = answerOrExit<CommandResult.ClipboardWritten>(outcome)
        echo(if (options.json) CommandResultCodec.encode(answer.result) else ClipboardText.set(characterCountOf(text)))
    }
}
