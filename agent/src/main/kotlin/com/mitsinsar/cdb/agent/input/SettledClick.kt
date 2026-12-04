package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.canWaitFor

private data class ClickAttempt(
    val mark: RecompositionMark,
    val click: TargetPoint,
)

internal class SettledClick(
    private val edtTargetPointer: EdtTargetPointer,
    private val recompositionWait: RecompositionWait,
    private val targetWait: TargetWait,
) {
    fun click(
        target: TapTarget,
        window: WindowSelector?,
        targetWait: TargetWaitRequest,
    ): TargetPoint {
        val request = PointerRequest(target, window, TAP_GESTURE, targetWait.copy(waitMs = NO_TARGET_WAIT_MS))
        val attempt = attemptUntilFound(request, targetWait)
        if (attempt.click is TargetPoint.Pointed) recompositionWait.awaitRecompositionSince(attempt.mark)
        return answerAfterWait(attempt.click)
    }

    // Each attempt takes its own mark: the screen may recompose while the target is awaited, and a mark from before
    // that would count those recompositions as the click's.
    private fun attemptUntilFound(
        request: PointerRequest,
        wait: TargetWaitRequest,
    ): ClickAttempt {
        if (!canWaitFor(request.target)) return attemptClick(request)
        return targetWait.readUntilFound(wait, { attemptClick(request) }) { attempt ->
            isWaitablePointMiss(attempt.click)
        }
    }

    private fun attemptClick(request: PointerRequest): ClickAttempt {
        val mark = recompositionWait.mark()
        return ClickAttempt(mark, clickOnEdt(request))
    }

    private fun clickOnEdt(request: PointerRequest): TargetPoint =
        when (val outcome = edtTargetPointer.pointOnce(request)) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> TargetPoint.Abandoned
            is EdtOutcome.Failed -> TargetPoint.Refused(agentErrorOf(outcome.error))
        }
}
