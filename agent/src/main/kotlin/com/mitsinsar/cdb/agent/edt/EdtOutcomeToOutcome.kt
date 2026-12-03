package com.mitsinsar.cdb.agent.edt

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal fun <T> EdtOutcome<T>.toOutcome(
    timeoutMessage: String,
    answer: (T) -> Outcome,
): Outcome =
    when (this) {
        is EdtOutcome.Done -> answer(value)
        EdtOutcome.TimedOut -> Outcome.Failure(AgentError.Timeout(timeoutMessage))
        is EdtOutcome.Failed -> Outcome.Failure(agentErrorOf(error))
    }
