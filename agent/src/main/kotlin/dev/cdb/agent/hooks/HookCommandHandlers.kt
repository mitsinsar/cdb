package dev.cdb.agent.hooks

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.startup.UiStartGate
import dev.cdb.agent.startup.noWindowBeforeUiStart
import dev.cdb.agent.wait.ComposeWindowClassLoader
import dev.cdb.protocol.request.COMMAND_ROUTES
import dev.cdb.protocol.request.COMMAND_STATE

internal fun hookCommandHandlers(
    gate: UiStartGate,
    edtRunner: EdtRunner,
): Map<String, CommandHandler> {
    val lookup = lazy { AppHooksLookup(ClassLoader.getSystemClassLoader(), ComposeWindowClassLoader(edtRunner)::find) }
    return mapOf(
        COMMAND_STATE to gate.guard(noWindowBeforeUiStart) { StateCommand(lookup.value, edtRunner) },
        COMMAND_ROUTES to gate.guard(noWindowBeforeUiStart) { RoutesCommand(lookup.value) },
    )
}
