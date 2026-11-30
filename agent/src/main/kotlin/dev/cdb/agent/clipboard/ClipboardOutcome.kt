package dev.cdb.agent.clipboard

import dev.cdb.agent.internalErrorOf
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal fun <T> ClipboardCall<T>.toOutcome(
    access: ClipboardAccess,
    result: (T) -> CommandResult,
): Outcome =
    when (this) {
        is ClipboardCall.Done -> Outcome.Success(result(value))
        ClipboardCall.TimedOut -> Outcome.Failure(AgentError.Timeout(access.timeoutMessage))
        is ClipboardCall.Failed -> Outcome.Failure(internalErrorOf(error))
    }
