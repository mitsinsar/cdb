package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.Context
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class WindowsCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "windows") {
    override fun help(context: Context): String = WindowText.WINDOWS_HELP

    override fun helpEpilog(context: Context): String = WindowText.WINDOWS_EXAMPLE

    override fun run() {
        val answer = answerOrExit<CommandResult.WindowList>(runner.runIfSupported(options.app, Command.ListWindows))
        val windows = answer.result.windows
        if (windows.isEmpty()) echo(WindowText.noShowingWindow(labelOf(answer.app)), err = true)
        if (options.json) {
            echo(WindowsPrinter.json(answer.app, windows).toJsonText())
            return
        }
        if (windows.isNotEmpty()) echo(WindowsPrinter.text(windows))
    }
}
