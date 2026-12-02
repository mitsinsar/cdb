package dev.cdb.agent

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.lifecycle.QuitCommand
import dev.cdb.agent.lifecycle.showingWindowClosingEvents
import dev.cdb.agent.logs.LogCapture
import dev.cdb.agent.logs.LogsCommand
import dev.cdb.agent.logs.systemCaptureSetup
import dev.cdb.agent.process.ProcessCommand
import dev.cdb.agent.process.isManagementModulePresent
import dev.cdb.agent.process.systemProcessReader
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.startup.UiStartGate
import dev.cdb.agent.startup.quitBeforeUiStart
import dev.cdb.protocol.request.COMMAND_LOGS
import dev.cdb.protocol.request.COMMAND_PROCESS
import dev.cdb.protocol.request.COMMAND_QUIT

internal fun appCommandHandlers(
    gate: UiStartGate,
    edtRunner: EdtRunner,
): Map<String, CommandHandler> {
    val logCapture = lazy { LogCapture(systemCaptureSetup()) }
    return mapOf(
        COMMAND_LOGS to LogsCommand(logCapture),
        COMMAND_QUIT to
            gate.guard(quitBeforeUiStart) {
                QuitCommand(
                    edtRunner,
                    ::showingWindowClosingEvents,
                    ::postToEventQueue,
                )
            },
        COMMAND_PROCESS to ProcessCommand(lazy(::systemProcessReader), ::isManagementModulePresent),
    )
}
