package dev.cdb.cli

import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError

internal data class NotFoundRefusal(
    val app: PortFile,
    val command: Command,
    val error: AgentError.NotFound,
)
