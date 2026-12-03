package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.lifecycle.QuitCommand
import com.mitsinsar.cdb.agent.lifecycle.showingWindowClosingEvents
import com.mitsinsar.cdb.agent.logs.LogCapture
import com.mitsinsar.cdb.agent.logs.LogsCommand
import com.mitsinsar.cdb.agent.logs.systemCaptureSetup
import com.mitsinsar.cdb.agent.process.ProcessCommand
import com.mitsinsar.cdb.agent.process.isManagementModulePresent
import com.mitsinsar.cdb.agent.process.systemProcessReader
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.startup.UiStartGate
import com.mitsinsar.cdb.agent.startup.quitBeforeUiStart
import com.mitsinsar.cdb.protocol.request.COMMAND_LOGS
import com.mitsinsar.cdb.protocol.request.COMMAND_PROCESS
import com.mitsinsar.cdb.protocol.request.COMMAND_QUIT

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
