package com.mitsinsar.cdb.cli.clipboard

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.validate
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.ClipboardText
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.input.keepTextOutOfErrors
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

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
