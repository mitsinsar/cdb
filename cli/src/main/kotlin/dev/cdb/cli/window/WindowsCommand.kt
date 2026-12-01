package dev.cdb.cli.window

import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.labelOf
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult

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
