package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SHORTEST_WAIT_POLL_MS
import com.mitsinsar.cdb.protocol.request.WaitCondition
import java.util.concurrent.TimeUnit

internal const val MIN_POLL_MS = 20L
internal const val POLL_TOO_SHORT_MESSAGE = "pollMs must be at least $SHORTEST_WAIT_POLL_MS"
internal const val NEGATIVE_DURATION_MESSAGE = "timeoutMs and quietForMs must not be negative"

internal data class WaitRequest(
    val condition: WaitCondition,
    val timeoutNanos: Long,
    val pollNanos: Long,
    val quietForNanos: Long,
)

internal sealed interface WaitRequestRead {
    data class Valid(
        val request: WaitRequest,
    ) : WaitRequestRead

    data class Invalid(
        val message: String,
    ) : WaitRequestRead
}

internal fun readWaitRequest(command: Command.Wait): WaitRequestRead {
    if (command.pollMs < SHORTEST_WAIT_POLL_MS) return WaitRequestRead.Invalid(POLL_TOO_SHORT_MESSAGE)
    if (command.timeoutMs < 0 || command.quietForMs < 0) return WaitRequestRead.Invalid(NEGATIVE_DURATION_MESSAGE)
    val request =
        WaitRequest(
            condition = command.condition,
            timeoutNanos = TimeUnit.MILLISECONDS.toNanos(command.timeoutMs),
            pollNanos = TimeUnit.MILLISECONDS.toNanos(maxOf(command.pollMs, MIN_POLL_MS)),
            quietForNanos = TimeUnit.MILLISECONDS.toNanos(command.quietForMs),
        )
    return WaitRequestRead.Valid(request)
}
