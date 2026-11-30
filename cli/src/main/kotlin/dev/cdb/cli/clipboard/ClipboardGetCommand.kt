package dev.cdb.cli.clipboard

import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.AppCommand
import dev.cdb.cli.ClipboardText
import dev.cdb.cli.CommandRunner
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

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
