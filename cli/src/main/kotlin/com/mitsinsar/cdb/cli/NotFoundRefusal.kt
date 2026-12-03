package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError

internal data class NotFoundRefusal(
    val app: PortFile,
    val command: Command,
    val error: AgentError.NotFound,
)
