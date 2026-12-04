package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.DEFAULT_WAIT_POLL_MS
import java.util.concurrent.TimeUnit

internal const val NO_TARGET_WAIT_MS = 0L
private val targetWaitPollNanos = TimeUnit.MILLISECONDS.toNanos(DEFAULT_WAIT_POLL_MS)

internal data class TargetWaitRequest(
    val waitMs: Long,
    val client: ClientLink,
)

internal class TargetWait(
    private val nanoTime: () -> Long,
    private val sleepNanos: (Long) -> Unit,
) {
    fun <T> readUntilFound(
        request: TargetWaitRequest,
        read: () -> T,
        isWaitableMiss: (T) -> Boolean,
    ): T {
        val deadlineNanos = nanoTime() + TimeUnit.MILLISECONDS.toNanos(request.waitMs)
        var result = read()
        while (isWaitableMiss(result)) {
            val remainingNanos = deadlineNanos - nanoTime()
            if (remainingNanos <= 0 || request.client.hasDisconnected()) return result
            sleepNanos(minOf(targetWaitPollNanos, remainingNanos))
            result = read()
        }
        return result
    }
}
