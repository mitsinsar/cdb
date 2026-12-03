package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.discovery.PortFile

internal sealed interface FoundApp {
    data class Found(
        val app: PortFile,
    ) : FoundApp

    data class Failed(
        val failure: CommandFailure,
    ) : FoundApp
}
