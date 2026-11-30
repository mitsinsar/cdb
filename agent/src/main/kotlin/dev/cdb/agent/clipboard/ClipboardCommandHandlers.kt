package dev.cdb.agent.clipboard

import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.startup.UiStartGate
import dev.cdb.agent.startup.noWindowBeforeUiStart
import dev.cdb.protocol.request.COMMAND_CLIPBOARD_GET
import dev.cdb.protocol.request.COMMAND_CLIPBOARD_SET

internal fun clipboardCommandHandlers(gate: UiStartGate): Map<String, CommandHandler> {
    val access = lazy { ClipboardAccess(AwtSystemClipboard(), CLIPBOARD_TIMEOUT_MS) }
    return mapOf(
        COMMAND_CLIPBOARD_GET to gate.guard(noWindowBeforeUiStart) { ClipboardGetCommand(access.value) },
        COMMAND_CLIPBOARD_SET to gate.guard(noWindowBeforeUiStart) { ClipboardSetCommand(access.value) },
    )
}
