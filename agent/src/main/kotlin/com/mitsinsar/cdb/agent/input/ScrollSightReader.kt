package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import java.util.concurrent.TimeUnit

private const val RECHECK_POLL_MS = 100L
private const val RECHECK_MS = 2_000L
private val recheckNanos = TimeUnit.MILLISECONDS.toNanos(RECHECK_MS)
private val recheckPollNanos = TimeUnit.MILLISECONDS.toNanos(RECHECK_POLL_MS)

internal data class StoppedSight(
    val request: Command.ScrollUntil,
    val observation: ScrollObservation,
    val runDeadlineNanos: Long,
)

internal sealed interface Recheck {
    data object StillStopped : Recheck

    data class Moved(
        val sight: ScrollSight.Seen,
    ) : Recheck

    data class Failed(
        val error: AgentError,
    ) : Recheck
}

internal class ScrollSightReader(
    private val edtTreeReader: EdtTreeReader,
    private val nanoTime: () -> Long,
    private val sleepNanos: (Long) -> Unit,
) {
    fun read(request: Command.ScrollUntil): ScrollSight =
        when (val outcome = edtTreeReader.read(request.window)) {
            is EdtOutcome.Done -> sightOf(outcome.value, request)
            EdtOutcome.TimedOut -> ScrollSight.Failed(AgentError.Timeout(edtTreeReader.timeoutMessage))
            is EdtOutcome.Failed -> ScrollSight.Failed(agentErrorOf(outcome.error))
        }

    fun readUntilMoved(stopped: StoppedSight): Recheck = readUntilMoved(stopped, recheckDeadlineOf(stopped))

    private fun recheckDeadlineOf(stopped: StoppedSight): Long {
        val recheckEnd = nanoTime() + recheckNanos
        return if (stopped.runDeadlineNanos - recheckEnd < 0) stopped.runDeadlineNanos else recheckEnd
    }

    private tailrec fun readUntilMoved(
        stopped: StoppedSight,
        deadlineNanos: Long,
    ): Recheck {
        if (nanoTime() - deadlineNanos >= 0) return Recheck.StillStopped
        sleepNanos(recheckPollNanos)
        val sight =
            when (val read = read(stopped.request)) {
                is ScrollSight.Seen -> read
                is ScrollSight.Failed -> return Recheck.Failed(read.error)
            }
        if (hasMoved(stopped.observation, sight.observation)) return Recheck.Moved(sight)
        return readUntilMoved(stopped, deadlineNanos)
    }
}
