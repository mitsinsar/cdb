package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.input.ShortcutRouter
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.startup.UiStartGate
import com.mitsinsar.cdb.agent.startup.noWindowBeforeUiStart
import com.mitsinsar.cdb.agent.window.WindowCommandSetup
import com.mitsinsar.cdb.agent.window.showingWindows
import com.mitsinsar.cdb.protocol.request.COMMAND_MENU
import com.mitsinsar.cdb.protocol.request.COMMAND_MENU_INVOKE

internal fun menuCommandHandlers(
    gate: UiStartGate,
    setup: Lazy<WindowCommandSetup>,
): Map<String, CommandHandler> {
    val showing = { setup.value.showingWindows() }
    return mapOf(
        COMMAND_MENU to gate.guard(noWindowBeforeUiStart) { ListMenuCommand(setup.value.edtRunner, showing) },
        COMMAND_MENU_INVOKE to gate.guard(noWindowBeforeUiStart) { InvokeMenuCommand(setup.value, showing) },
    )
}

internal fun menuShortcutRouter(setup: WindowCommandSetup): ShortcutRouter =
    MenuShortcutRouter(setup, { setup.showingWindows() }, ::isScreenMenuBarNow)
