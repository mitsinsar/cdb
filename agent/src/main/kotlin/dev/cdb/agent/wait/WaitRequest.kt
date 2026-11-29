package dev.cdb.agent.wait

import dev.cdb.protocol.request.WaitCondition

internal data class WaitRequest(
    val condition: WaitCondition,
    val timeoutNanos: Long,
    val pollNanos: Long,
    val quietForNanos: Long,
)
