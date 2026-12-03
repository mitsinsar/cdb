package com.mitsinsar.cdb.cli.clipboard

import com.github.ajalt.clikt.core.Context
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.ClipboardText
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal class ClipboardGetCommand(
    private val runner: CommandRunner,
    private val isStdoutTerminal: Boolean,
) : AppCommand(name = "get") {
    override fun help(context: Context): String = ClipboardText.GET_HELP

    override fun helpEpilog(context: Context): String = ClipboardText.GET_EXAMPLE

    override fun run() {
        val outcome = runner.runIfSupported(options.app, Command.ClipboardGet)
        val answer = answerOrExit<CommandResult.ClipboardText>(outcome)
        if (options.json) {
            echo(CommandResultCodec.encode(answer.result))
            return
        }
        val text = answer.result.text
        if (text.isNullOrEmpty()) return
        echo(text, trailingNewline = isStdoutTerminal)
    }
}
