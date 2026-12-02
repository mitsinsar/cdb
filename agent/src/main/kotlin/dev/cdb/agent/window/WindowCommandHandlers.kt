package dev.cdb.agent.window

import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.startup.UiStartGate
import dev.cdb.agent.startup.noWindowBeforeUiStart
import dev.cdb.agent.startup.noWindowsBeforeUiStart
import dev.cdb.protocol.request.COMMAND_WINDOW
import dev.cdb.protocol.request.COMMAND_WINDOWS

internal fun windowCommandHandlers(
    gate: UiStartGate,
    setup: Lazy<WindowCommandSetup>,
): Map<String, CommandHandler> {
    val showing = { showingWindowHandles(setup.value.post) }
    return mapOf(
        COMMAND_WINDOWS to gate.guard(noWindowsBeforeUiStart) { WindowsCommand(setup.value.edtRunner, showing) },
        COMMAND_WINDOW to gate.guard(noWindowBeforeUiStart) { ChangeWindowCommand(setup.value, showing) },
    )
}
