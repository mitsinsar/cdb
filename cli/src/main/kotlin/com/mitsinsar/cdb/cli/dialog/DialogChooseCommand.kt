package com.mitsinsar.cdb.cli.dialog

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class DialogChooseCommand(
    private val runner: CommandRunner,
    private val environment: DialogEnvironment,
) : AppCommand(name = "choose") {
    private val window by windowOption(FileDialogText.WINDOW_OPTION_HELP)
    private val paths by argument(help = FileDialogText.CHOOSE_PATHS_HELP).multiple(required = true)

    override fun help(context: Context): String = FileDialogText.CHOOSE_HELP

    override fun helpEpilog(context: Context): String = FileDialogText.CHOOSE_EXAMPLE

    override fun run() {
        val absolutePaths = paths.map { raw -> absolutePathOf(raw, environment.workingDirectory) }
        val outcome = runner.runIfSupported(options.app, Command.DialogChoose(window, absolutePaths))
        val answer = answerOrExit<CommandResult.FileDialogChosen>(outcome)
        echo(if (options.json) DialogPrinter.choseJson(answer.app, answer.result).toJsonText() else text(answer.result))
        echo(panelNoteFor(environment.osName), err = true)
        if (!answer.result.areFilesSet) echo(FILES_NOT_SET_NOTE, err = true)
    }

    private fun text(chosen: CommandResult.FileDialogChosen): String =
        FileDialogText.chose(chosen.paths, chosen.window.title)
}
