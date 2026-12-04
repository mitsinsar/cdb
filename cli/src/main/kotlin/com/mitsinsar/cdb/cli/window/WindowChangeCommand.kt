package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.dialog.CLI_FILE_DIALOG_NAMES
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.response.WindowResult

internal abstract class WindowChangeCommand(
    name: String,
    private val runner: CommandRunner,
) : AppCommand(name = name) {
    private val window by windowOption(WindowChangeText.WINDOW_OPTION_HELP)

    protected abstract fun change(): WindowChange

    override fun run() {
        val change = change()
        val outcome = runner.runIfSupported(options.app, Command.ChangeWindow(window, change))
        val answer = answerOrExit<WindowResult>(outcome)
        val checked = windowChangeOutcomeOf(answer, change, CLI_FILE_DIALOG_NAMES)
        when (val changeOutcome = withModalCause(checked, change) { app -> showingWindowsOf(runner, app) }) {
            is WindowChangeOutcome.Changed -> reportChanged(changeOutcome)
            is WindowChangeOutcome.NotAsAsked -> reportNotAsAsked(changeOutcome)
            is WindowChangeOutcome.Failed -> exitWith(changeOutcome.failure)
        }
    }

    private fun reportChanged(changed: WindowChangeOutcome.Changed) {
        if (options.json) {
            echo(WindowChangePrinter.json(changed.app, changed.window).toJsonText())
            return
        }
        echo(changed.text)
    }

    private fun reportNotAsAsked(notAsAsked: WindowChangeOutcome.NotAsAsked) {
        if (options.json) echo(WindowChangePrinter.json(notAsAsked.app, notAsAsked.window).toJsonText())
        exitWith(CommandFailure(ExitCode.CHECK_FAILED, notAsAsked.message))
    }
}
