package dev.cdb.cli

import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.response.CommandResult

internal sealed interface RunOutcome {
    data class Succeeded(
        val app: PortFile,
        val result: CommandResult,
    ) : RunOutcome

    data class Failed(
        val failure: CommandFailure,
    ) : RunOutcome
}
