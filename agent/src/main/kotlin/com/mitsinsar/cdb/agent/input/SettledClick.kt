package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.response.canWaitFor

private data class ClickAttempt(
    val mark: RecompositionMark,
    val click: TargetPoint,
)

internal class SettledClick(
    private val inViewPointer: InViewPointer,
    private val recompositionWait: RecompositionWait,
    private val targetWait: TargetWait,
) {
    fun click(request: PointerRequest): TargetPoint {
        val clickRequest = request.copy(targetWait = request.targetWait.copy(waitMs = NO_TARGET_WAIT_MS))
        val attempt = attemptUntilFound(clickRequest, request.targetWait)
        if (attempt.click == TargetPoint.ScrolledOut) return clickInView(clickRequest)
        return answerAfterWait(settled(attempt))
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

    private fun clickInView(request: PointerRequest): TargetPoint =
        pointAfterScrolling(inViewPointer.scrollToTarget(request)) { settled(attemptClick(request)) }

    private fun attemptClick(request: PointerRequest): ClickAttempt {
        val mark = recompositionWait.mark()
        return ClickAttempt(mark, inViewPointer.pointOnce(request))
    }

    private fun settled(attempt: ClickAttempt): TargetPoint {
        if (attempt.click is TargetPoint.Pointed) recompositionWait.awaitRecompositionSince(attempt.mark)
        return attempt.click
    }
}
