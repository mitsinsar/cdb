package dev.cdb.cli

import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.response.CommandResult

internal data class AppAnswer<T : CommandResult>(
    val app: PortFile,
    val result: T,
)
