package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.dialog.DialogPrinter
import com.mitsinsar.cdb.cli.dialog.FILES_NOT_SET_NOTE
import com.mitsinsar.cdb.cli.dialog.FileDialogText
import com.mitsinsar.cdb.cli.dialog.panelNoteFor
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.DialogCancelRequest
import com.mitsinsar.cdb.mcp.tools.cdb.DialogChooseRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal fun chooseInDialog(
    request: DialogChooseRequest,
    runner: CommandRunner,
    osName: String,
): ToolAnswer {
    val command = Command.DialogChoose(windowOf(request.window), request.paths)
    return typedOutcomeOf<CommandResult.FileDialogChosen>(runner.runIfSupported(request.app, command))
        .toAnswer { answer ->
            val chosen = answer.result
            val notes = listOfNotNull(panelNoteFor(osName), FILES_NOT_SET_NOTE.takeUnless { chosen.areFilesSet })
            succeeded(
                FileDialogText.chose(chosen.paths, chosen.window.title),
                DialogPrinter.choseJson(answer.app, chosen),
                notes,
            )
        }
}

internal fun cancelDialog(
    request: DialogCancelRequest,
    runner: CommandRunner,
    osName: String,
): ToolAnswer {
    val command = Command.DialogCancel(windowOf(request.window))
    return typedOutcomeOf<CommandResult.FileDialogCancelled>(runner.runIfSupported(request.app, command))
        .toAnswer { answer ->
            val cancelled = answer.result
            succeeded(
                FileDialogText.cancelled(cancelled.window.title),
                DialogPrinter.cancelledJson(answer.app, cancelled),
                listOf(panelNoteFor(osName)),
            )
        }
}
