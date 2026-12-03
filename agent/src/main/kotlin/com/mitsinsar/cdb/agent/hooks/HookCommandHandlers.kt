package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.input.RecompositionWait
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.startup.UiStartGate
import com.mitsinsar.cdb.agent.startup.noWindowBeforeUiStart
import com.mitsinsar.cdb.agent.wait.ComposeWindowClassLoader
import com.mitsinsar.cdb.protocol.request.COMMAND_OPEN
import com.mitsinsar.cdb.protocol.request.COMMAND_ROUTES
import com.mitsinsar.cdb.protocol.request.COMMAND_STATE

internal fun hookCommandHandlers(
    gate: UiStartGate,
    edtRunner: EdtRunner,
    recompositionWait: Lazy<RecompositionWait>,
): Map<String, CommandHandler> {
    val lookup = lazy { AppHooksLookup(ClassLoader.getSystemClassLoader(), ComposeWindowClassLoader(edtRunner)::find) }
    return mapOf(
        COMMAND_STATE to gate.guard(noWindowBeforeUiStart) { StateCommand(lookup.value, edtRunner, System::nanoTime) },
        COMMAND_ROUTES to gate.guard(noWindowBeforeUiStart) { RoutesCommand(lookup.value) },
        COMMAND_OPEN to
            gate.guard(noWindowBeforeUiStart) { OpenCommand(lookup.value, edtRunner, recompositionWait.value) },
    )
}
