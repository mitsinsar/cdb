package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.STOPPED_SCROLL_RECHECK_MS
import com.mitsinsar.cdb.protocol.response.AgentError
import java.util.concurrent.TimeUnit

internal data class StoppedSight(
    val run: ScrollRun,
    val observation: ScrollObservation,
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
    private val targetWait: TargetWait,
    private val nanoTime: () -> Long,
) {
    fun read(request: Command.ScrollUntil): ScrollSight =
        when (val outcome = edtTreeReader.read(request.window)) {
            is EdtOutcome.Done -> sightOf(outcome.value, request)
            EdtOutcome.TimedOut -> ScrollSight.Failed(AgentError.Timeout(edtTreeReader.timeoutMessage))
            is EdtOutcome.Failed -> ScrollSight.Failed(agentErrorOf(outcome.error))
        }

    fun readUntilMoved(stopped: StoppedSight): Recheck {
        val run = stopped.run
        val waitRequest = TargetWaitRequest(recheckMsOf(run), run.client)
        val sight =
            targetWait.readUntilFound(waitRequest, { read(run.request) }) { sight ->
                isStill(sight, stopped.observation)
            }
        return recheckOf(sight, stopped.observation)
    }

    private fun recheckMsOf(run: ScrollRun): Long {
        val msLeftInRun = TimeUnit.NANOSECONDS.toMillis(run.deadlineNanos - nanoTime())
        return minOf(STOPPED_SCROLL_RECHECK_MS, msLeftInRun).coerceAtLeast(0L)
    }
}

private fun isStill(
    sight: ScrollSight,
    stoppedAt: ScrollObservation,
): Boolean = sight is ScrollSight.Seen && !hasMoved(stoppedAt, sight.observation)

private fun recheckOf(
    sight: ScrollSight,
    stoppedAt: ScrollObservation,
): Recheck =
    when (sight) {
        is ScrollSight.Failed -> Recheck.Failed(sight.error)
        is ScrollSight.Seen -> seenRecheckOf(sight, stoppedAt)
    }

private fun seenRecheckOf(
    sight: ScrollSight.Seen,
    stoppedAt: ScrollObservation,
): Recheck {
    if (hasMoved(stoppedAt, sight.observation)) return Recheck.Moved(sight)
    return Recheck.StillStopped
}
