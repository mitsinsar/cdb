package com.mitsinsar.cdb.cli.dialog

import com.github.ajalt.clikt.core.Context
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class DialogCancelCommand(
    private val runner: CommandRunner,
    private val osName: String,
) : AppCommand(name = "cancel") {
    private val window by windowOption(FileDialogText.WINDOW_OPTION_HELP)

    override fun help(context: Context): String = FileDialogText.CANCEL_HELP

    override fun helpEpilog(context: Context): String = FileDialogText.CANCEL_EXAMPLE

    override fun run() {
        val outcome = runner.runIfSupported(options.app, Command.DialogCancel(window))
        val answer = answerOrExit<CommandResult.FileDialogCancelled>(outcome)
        echo(
            if (options.json) {
                DialogPrinter
                    .cancelledJson(
                        answer.app,
                        answer.result,
                    ).toJsonText()
            } else {
                text(answer.result)
            },
        )
        echo(panelNoteFor(osName), err = true)
    }

    private fun text(cancelled: CommandResult.FileDialogCancelled): String =
        FileDialogText.cancelled(cancelled.window.title)
}
