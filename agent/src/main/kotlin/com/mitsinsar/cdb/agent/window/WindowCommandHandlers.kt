package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.dialog.DialogCancelCommand
import com.mitsinsar.cdb.agent.dialog.DialogChooseCommand
import com.mitsinsar.cdb.agent.dialog.FileSystemPathFacts
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.startup.UiStartGate
import com.mitsinsar.cdb.agent.startup.noWindowBeforeUiStart
import com.mitsinsar.cdb.agent.startup.noWindowsBeforeUiStart
import com.mitsinsar.cdb.protocol.request.COMMAND_DIALOG_CANCEL
import com.mitsinsar.cdb.protocol.request.COMMAND_DIALOG_CHOOSE
import com.mitsinsar.cdb.protocol.request.COMMAND_WINDOW
import com.mitsinsar.cdb.protocol.request.COMMAND_WINDOWS

internal fun windowCommandHandlers(
    gate: UiStartGate,
    setup: Lazy<WindowCommandSetup>,
): Map<String, CommandHandler> {
    val showing = { showingWindowHandles(setup.value.post, setup.value.fileDialogFiles) }
    return mapOf(
        COMMAND_WINDOWS to gate.guard(noWindowsBeforeUiStart) { WindowsCommand(setup.value.edtRunner, showing) },
        COMMAND_WINDOW to gate.guard(noWindowBeforeUiStart) { ChangeWindowCommand(setup.value, showing) },
        COMMAND_DIALOG_CHOOSE to
            gate.guard(noWindowBeforeUiStart) {
                DialogChooseCommand(setup.value.edtRunner, showing, FileSystemPathFacts)
            },
        COMMAND_DIALOG_CANCEL to
            gate.guard(noWindowBeforeUiStart) { DialogCancelCommand(setup.value.edtRunner, showing) },
    )
}
