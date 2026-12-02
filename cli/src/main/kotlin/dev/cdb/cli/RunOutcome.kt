package dev.cdb.cli

import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult

internal sealed interface RunOutcome {
    data class Succeeded(
        val app: PortFile,
        val result: CommandResult,
    ) : RunOutcome

    data class Failed(
        val failure: CommandFailure,
        val refusal: AgentRefusal? = null,
        val lostAnswer: LostAnswer? = null,
    ) : RunOutcome
}

internal data class LostAnswer(
    val app: PortFile,
    val command: Command,
)

internal data class AgentRefusal(
    val app: PortFile,
    val error: AgentError,
    val command: Command,
)
