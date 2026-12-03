package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class LogsCommand(
    private val capture: Lazy<LogCapture>,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val logs = command as Command.Logs
        return Outcome.Success(capture.value.read(logs.after, logs.limit))
    }
}
