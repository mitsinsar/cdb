package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult

internal sealed interface RunOutcome {
    data class Succeeded(
        val app: PortFile,
        val result: CommandResult,
        val note: String? = null,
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
