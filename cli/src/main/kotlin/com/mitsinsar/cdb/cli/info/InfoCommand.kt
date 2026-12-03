package com.mitsinsar.cdb.cli.info

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class InfoCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "info") {
    private val withThreads by option(InfoText.THREADS_FLAG, help = InfoText.THREADS_HELP).flag()

    override fun help(context: Context): String = InfoText.HELP

    override fun helpEpilog(context: Context): String = InfoText.EXAMPLE

    override fun run() {
        val outcome = runner.runIfSupported(options.app, Command.ProcessInfo(withThreads))
        val answer = answerOrExit<CommandResult.ProcessReport>(outcome)
        echo(render(processViewOf(answer.app, answer.result)))
    }

    private fun render(view: ProcessView): String {
        if (options.json) return InfoJson.json(view).toJsonText()
        return InfoPrinter.text(view)
    }
}
