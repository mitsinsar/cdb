package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal sealed interface WaitStep {
    data class Done(
        val outcome: Outcome,
    ) : WaitStep

    data class Continue(
        val edtNanos: Long,
    ) : WaitStep
}
