package dev.cdb.agent

import dev.cdb.agent.logs.LogCapture
import dev.cdb.agent.logs.LogsCommand
import dev.cdb.agent.logs.systemCaptureSetup
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.COMMAND_LOGS

internal fun appCommandHandlers(): Map<String, CommandHandler> {
    val logCapture = lazy { LogCapture(systemCaptureSetup()) }
    return mapOf(COMMAND_LOGS to LogsCommand(logCapture))
}
