package dev.cdb.agent.wait

import dev.cdb.protocol.response.Response.Outcome

internal sealed interface WaitResult {
    data class Answered(
        val outcome: Outcome,
    ) : WaitResult

    data object Cancelled : WaitResult
}
