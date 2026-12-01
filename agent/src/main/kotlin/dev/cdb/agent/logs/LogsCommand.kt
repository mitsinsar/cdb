package dev.cdb.agent.logs

import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.Response.Outcome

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
