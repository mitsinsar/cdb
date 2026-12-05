package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.response.canWaitFor

private data class ClickAttempt(
    val mark: RecompositionMark,
    val pointing: Pointing,
)

internal class SettledClick(
    private val inViewPointer: InViewPointer,
    private val recompositionWait: RecompositionWait,
    private val targetWait: TargetWait,
) {
    fun click(request: PointerRequest): TargetPoint {
        val clickRequest = request.copy(targetWait = request.targetWait.copy(waitMs = NO_TARGET_WAIT_MS))
        val attempt = attemptUntilFound(clickRequest, request.targetWait)
        awaitSettling(attempt)
        val pointing = attempt.pointing
        if (pointing !is Pointing.Final) return clickInView(clickRequest)
        return answerAfterWait(pointing.point)
    }

    // Each attempt takes its own mark: the screen may recompose while the target is awaited, and a mark from before
    // that would count those recompositions as the click's.
    private fun attemptUntilFound(
        request: PointerRequest,
        wait: TargetWaitRequest,
    ): ClickAttempt {
        if (!canWaitFor(request.target)) return attemptClick(request)
        return targetWait.readUntilFound(wait, { attemptClick(request) }) { attempt ->
            isWaitablePointingMiss(attempt.pointing)
        }
    }

    private fun clickInView(request: PointerRequest): TargetPoint =
        pointAfterScrolling(inViewPointer.scrollToTarget(request), request.targetWait.client) { pick ->
            val attempt = attemptClick(request.copy(pick = pick))
            awaitSettling(attempt)
            attempt.pointing
        }

    private fun attemptClick(request: PointerRequest): ClickAttempt {
        val mark = recompositionWait.mark()
        return ClickAttempt(mark, inViewPointer.pointOnce(request))
    }

    private fun awaitSettling(attempt: ClickAttempt) {
        val pointing = attempt.pointing
        if (pointing !is Pointing.Final || pointing.point !is TargetPoint.Pointed) return
        recompositionWait.awaitRecompositionSince(attempt.mark)
    }
}
