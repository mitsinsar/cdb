package dev.cdb.agent.clipboard

import dev.cdb.agent.input.FocusFinder
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.startup.UiStartGate
import dev.cdb.agent.startup.noWindowBeforeUiStart
import dev.cdb.protocol.request.CLIPBOARD_TIMEOUT_MS
import dev.cdb.protocol.request.COMMAND_CLIPBOARD_GET
import dev.cdb.protocol.request.COMMAND_CLIPBOARD_SET
import dev.cdb.protocol.request.COMMAND_PASTE

internal fun clipboardCommandHandlers(
    gate: UiStartGate,
    focusFinder: Lazy<FocusFinder>,
    pasteKeys: Lazy<PasteKeys>,
): Map<String, CommandHandler> {
    val access = lazy { ClipboardAccess(AwtSystemClipboard(), TimedClipboardWait(CLIPBOARD_TIMEOUT_MS)) }
    return mapOf(
        COMMAND_CLIPBOARD_GET to gate.guard(noWindowBeforeUiStart) { ClipboardGetCommand(access.value) },
        COMMAND_CLIPBOARD_SET to gate.guard(noWindowBeforeUiStart) { ClipboardSetCommand(access.value) },
        COMMAND_PASTE to
            gate.guard(noWindowBeforeUiStart) { PasteCommand(focusFinder.value, pasteKeys.value, access.value) },
    )
}
