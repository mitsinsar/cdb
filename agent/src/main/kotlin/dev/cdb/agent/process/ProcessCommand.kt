package dev.cdb.agent.process

import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.Response.Outcome

internal class ProcessCommand(
    private val reader: Lazy<ProcessReader>,
    private val hasManagement: () -> Boolean,
) : CommandHandler {
    // The module check must come before the reader is built: building it loads java.management classes, which
    // throw a LinkageError on a runtime without that module.
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        if (!hasManagement()) return Outcome.Failure(AgentError.Internal(ProcessText.NO_MANAGEMENT))
        val request = command as Command.ProcessInfo
        return Outcome.Success(reader.value.read(request.withThreads))
    }
}
