package dev.cdb.agent.window

import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.startup.UiStartGate
import dev.cdb.agent.startup.noWindowsBeforeUiStart
import dev.cdb.protocol.request.COMMAND_WINDOWS

internal fun windowCommandHandlers(
    gate: UiStartGate,
    setup: WindowCommandSetup,
): Map<String, CommandHandler> {
    val showing = { showingWindowHandles(setup.post) }
    return mapOf(
        COMMAND_WINDOWS to gate.guard(noWindowsBeforeUiStart) { WindowsCommand(setup.edtRunner, showing) },
    )
}
