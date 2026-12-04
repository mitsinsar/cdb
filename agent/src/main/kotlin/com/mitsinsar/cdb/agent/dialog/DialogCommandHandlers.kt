package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.startup.UiStartGate
import com.mitsinsar.cdb.agent.startup.noWindowBeforeUiStart
import com.mitsinsar.cdb.agent.window.WindowCommandSetup
import com.mitsinsar.cdb.agent.window.showingWindows
import com.mitsinsar.cdb.protocol.request.COMMAND_DIALOG_CANCEL
import com.mitsinsar.cdb.protocol.request.COMMAND_DIALOG_CHOOSE

internal fun dialogCommandHandlers(
    gate: UiStartGate,
    setup: Lazy<WindowCommandSetup>,
): Map<String, CommandHandler> {
    val showing = { setup.value.showingWindows() }
    return mapOf(
        COMMAND_DIALOG_CHOOSE to
            gate.guard(noWindowBeforeUiStart) {
                DialogChooseCommand(setup.value.edtRunner, showing, FileSystemPathFacts)
            },
        COMMAND_DIALOG_CANCEL to
            gate.guard(noWindowBeforeUiStart) { DialogCancelCommand(setup.value.edtRunner, showing) },
    )
}
