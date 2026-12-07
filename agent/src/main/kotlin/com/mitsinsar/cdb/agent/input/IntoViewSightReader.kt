package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.protocol.request.STOPPED_SCROLL_RECHECK_MS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.isSamePlace
import java.util.concurrent.TimeUnit

internal val intoViewRecheckNanos = TimeUnit.MILLISECONDS.toNanos(STOPPED_SCROLL_RECHECK_MS)

internal data class StayedPut(
    val request: ScrollIntoViewRequest,
    val bounds: Bounds,
    val recheckNanosLeft: Long,
)

internal sealed interface RecheckedSight {
    data object StillPut : RecheckedSight

    data class Changed(
        val sight: IntoViewSight,
        val recheckNanosLeft: Long,
    ) : RecheckedSight
}

internal class IntoViewSightReader(
    private val edtTreeReader: EdtTreeReader,
    private val targetWait: TargetWait,
    private val nanoTime: () -> Long,
) {
    val timeoutMessage: String get() = edtTreeReader.timeoutMessage

    fun look(request: ScrollIntoViewRequest): IntoViewSight =
        when (val outcome = edtTreeReader.read(request.window)) {
            is EdtOutcome.Done -> intoViewSightOf(outcome.value, request)
            EdtOutcome.TimedOut -> IntoViewSight.Lost(AgentError.Timeout(edtTreeReader.timeoutMessage))
            is EdtOutcome.Failed -> IntoViewSight.Lost(agentErrorOf(outcome.error))
        }

    fun lookWhileStill(stayedPut: StayedPut): RecheckedSight {
        val startNanos = nanoTime()
        val waitMs = TimeUnit.NANOSECONDS.toMillis(stayedPut.recheckNanosLeft)
        val waitRequest = TargetWaitRequest(waitMs, stayedPut.request.client)
        val sight =
            targetWait.readUntilFound(waitRequest, { look(stayedPut.request) }) { seen ->
                isStill(seen, stayedPut.bounds)
            }
        if (isStill(sight, stayedPut.bounds)) return RecheckedSight.StillPut
        return RecheckedSight.Changed(sight, stayedPut.recheckNanosLeft - (nanoTime() - startNanos))
    }
}

private fun isStill(
    sight: IntoViewSight,
    stayedAt: Bounds,
): Boolean = sight is IntoViewSight.OutOfView && isSamePlace(stayedAt, sight.node.bounds)
