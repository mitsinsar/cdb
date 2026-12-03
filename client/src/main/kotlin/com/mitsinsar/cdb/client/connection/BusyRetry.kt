package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response

internal const val FIRST_BUSY_PAUSE_MS = 20L
private const val LONGEST_BUSY_PAUSE_MS = 500L
private const val NANOS_PER_MILLI = 1_000_000L

internal data class RetryClock(
    val nowMs: () -> Long,
    val pause: (Long) -> Unit,
)

internal val systemRetryClock = RetryClock({ System.nanoTime() / NANOS_PER_MILLI }, Thread::sleep)

private data class BusyRetry(
    val deadlineMs: Long,
    val pauseMs: Long,
    val clock: RetryClock,
    val send: () -> ClientResult,
)

// The agent answers busy without reading the request, so sending it again cannot run the command twice.
internal fun sendWhileBusy(
    budgetMs: Long,
    clock: RetryClock,
    send: () -> ClientResult,
): ClientResult = retryWhileBusy(BusyRetry(clock.nowMs() + budgetMs, FIRST_BUSY_PAUSE_MS, clock, send))

private tailrec fun retryWhileBusy(retry: BusyRetry): ClientResult {
    val result = retry.send()
    if (!isBusy(result)) return result
    val leftMs = retry.deadlineMs - retry.clock.nowMs()
    if (leftMs <= 0) return ClientResult.Unreachable(ConnectionText.AGENT_BUSY)
    retry.clock.pause(minOf(retry.pauseMs, leftMs))
    return retryWhileBusy(retry.copy(pauseMs = minOf(retry.pauseMs * 2, LONGEST_BUSY_PAUSE_MS)))
}

private fun isBusy(result: ClientResult): Boolean = (result as? ClientResult.Answered)?.outcome?.let(::isBusy) == true

internal fun isBusy(outcome: Response.Outcome): Boolean = outcome == Response.Outcome.Failure(AgentError.Busy)
