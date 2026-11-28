package dev.cdb.agent.edt

import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal fun <T> EdtOutcome<T>.toOutcome(
    timeoutMessage: String,
    toResult: (T) -> CommandResult,
): Outcome =
    when (this) {
        is EdtOutcome.Done -> Outcome.Success(toResult(value))
        EdtOutcome.TimedOut -> Outcome.Failure(AgentError.Timeout(timeoutMessage))
        is EdtOutcome.Failed -> Outcome.Failure(AgentError.Internal(error.message ?: error.toString()))
    }
