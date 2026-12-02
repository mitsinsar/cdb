package dev.cdb.cli

import dev.cdb.protocol.discovery.PortFile

internal sealed interface FoundApp {
    data class Found(
        val app: PortFile,
    ) : FoundApp

    data class Failed(
        val failure: CommandFailure,
    ) : FoundApp
}
