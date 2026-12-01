package dev.cdb.cli.window

import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.unexpectedResult
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowChange
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.WindowResult
import dev.cdb.protocol.window.WindowInfo

internal abstract class WindowChangeCommand(
    name: String,
    private val runner: CommandRunner,
) : AppCommand(name = name) {
    private val window by windowOption(WindowChangeText.WINDOW_OPTION_HELP)

    protected abstract fun change(): WindowChange

    protected abstract fun doneText(
        window: WindowInfo,
        app: PortFile,
    ): String

    override fun run() {
        val change = change()
        val outcome = runner.runIfSupported(options.app, Command.ChangeWindow(window, change))
        val answer = answerOrExit<WindowResult>(outcome)
        when (val result = answer.result) {
            is CommandResult.WindowChanged -> reportChanged(answer.app, change, result.window)
            is CommandResult.WindowRefused -> exitWith(refusedFailure(result, change, answer.app))
            else -> exitWith(unexpectedResult(answer.app))
        }
    }

    private fun reportChanged(
        app: PortFile,
        change: WindowChange,
        window: WindowInfo,
    ) {
        if (options.json) echo(WindowChangePrinter.json(app, window).toJsonText())
        when (val check = checkWindowChange(change, window, app)) {
            ChangeCheck.Done -> if (!options.json) echo(doneText(window, app))
            is ChangeCheck.NotAsAsked -> exitWith(CommandFailure(ExitCode.CHECK_FAILED, check.message))
        }
    }
}

private fun refusedFailure(
    refused: CommandResult.WindowRefused,
    change: WindowChange,
    app: PortFile,
): CommandFailure = CommandFailure(ExitCode.BAD_USAGE, WindowRefusalText.refusal(refused, change, app))
