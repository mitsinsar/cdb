package com.mitsinsar.cdb.agent.clipboard

import com.mitsinsar.cdb.agent.input.FocusFinder
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.startup.UiStartGate
import com.mitsinsar.cdb.agent.startup.noWindowBeforeUiStart
import com.mitsinsar.cdb.protocol.request.CLIPBOARD_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.COMMAND_CLIPBOARD_GET
import com.mitsinsar.cdb.protocol.request.COMMAND_CLIPBOARD_SET
import com.mitsinsar.cdb.protocol.request.COMMAND_PASTE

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
