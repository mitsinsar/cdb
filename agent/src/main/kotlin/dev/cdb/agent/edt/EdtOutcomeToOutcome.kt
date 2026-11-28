package dev.cdb.agent.edt

import dev.cdb.agent.internalErrorOf
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.Response.Outcome

internal fun <T> EdtOutcome<T>.toOutcome(
    timeoutMessage: String,
    answer: (T) -> Outcome,
): Outcome =
    when (this) {
        is EdtOutcome.Done -> answer(value)
        EdtOutcome.TimedOut -> Outcome.Failure(AgentError.Timeout(timeoutMessage))
        is EdtOutcome.Failed -> Outcome.Failure(internalErrorOf(error))
    }
