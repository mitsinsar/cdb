package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal sealed interface WaitResult {
    data class Answered(
        val outcome: Outcome,
    ) : WaitResult

    data object Cancelled : WaitResult
}
