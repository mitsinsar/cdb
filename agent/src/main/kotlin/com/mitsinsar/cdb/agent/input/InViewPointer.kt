package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.SCROLL_TO_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector

private const val ENDS_OF_A_PAIR = 2

internal class InViewPointer(
    private val edtTargetPointer: EdtTargetPointer,
    private val scrollIntoView: ScrollIntoView,
) {
    val timeoutMessage: String get() = edtTargetPointer.timeoutMessage

    fun point(request: PointerRequest): EdtOutcome<TargetPoint> {
        val found = edtTargetPointer.point(request)
        if ((found as? EdtOutcome.Done)?.value != TargetPoint.ScrolledOut) return found
        return EdtOutcome.Done(pointAfterScrolling(scrollToTarget(request)) { pointOnce(request) })
    }

    fun pointOnce(request: PointerRequest): TargetPoint =
        when (val outcome = edtTargetPointer.pointOnce(request)) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> TargetPoint.Abandoned
            is EdtOutcome.Failed -> TargetPoint.Refused(agentErrorOf(outcome.error))
        }

    fun scrollToTarget(request: PointerRequest): IntoViewResult =
        scrollIntoView.scroll(intoViewRequest(request.target, request.window, request.targetWait))

    fun pointPair(request: PointerPairRequest): EdtOutcome<TargetPair> {
        val found = edtTargetPointer.pointPair(request)
        val scrolledOut = (found as? EdtOutcome.Done)?.value as? TargetPair.ScrolledOut ?: return found
        return EdtOutcome.Done(pairAfterScrolling(withoutWait(request), scrolledOut, PairScrolling()))
    }

    private tailrec fun pairAfterScrolling(
        request: PointerPairRequest,
        scrolledOut: TargetPair.ScrolledOut,
        scrolling: PairScrolling,
    ): TargetPair {
        if (scrolling.scrolledEnds == ENDS_OF_A_PAIR) return TargetPair.Refused(stillScrolledOutError(scrolling.steps))
        val scrolled = scrollIntoView.scroll(intoViewRequest(scrolledOut.end, request.window, request.targetWait))
        val steps =
            when (scrolled) {
                is IntoViewResult.InView -> scrolling.steps + scrolled.steps
                is IntoViewResult.StillScrolledOut -> return stillScrolledOutPair(scrolling.steps + scrolled.steps)
                is IntoViewResult.Stopped -> return TargetPair.Refused(scrolled.error)
            }
        val pair = pairOnce(request)
        if (pair !is TargetPair.ScrolledOut) return pairWithScrolledSteps(pair, steps)
        return pairAfterScrolling(request, pair, PairScrolling(steps, scrolling.scrolledEnds + 1))
    }

    private fun pairOnce(request: PointerPairRequest): TargetPair =
        when (val outcome = edtTargetPointer.pointPair(request)) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> TargetPair.Abandoned
            is EdtOutcome.Failed -> TargetPair.Refused(agentErrorOf(outcome.error))
        }

    private fun intoViewRequest(
        target: TapTarget,
        window: WindowSelector?,
        targetWait: TargetWaitRequest,
    ): ScrollIntoViewRequest = ScrollIntoViewRequest(target, window, SCROLL_TO_DEFAULT_MAX_STEPS, targetWait.client)

    private data class PairScrolling(
        val steps: Int = 0,
        val scrolledEnds: Int = 0,
    )
}

internal fun pointAfterScrolling(
    scrolled: IntoViewResult,
    point: () -> TargetPoint,
): TargetPoint =
    when (scrolled) {
        is IntoViewResult.InView -> pointWithScrolledSteps(point(), scrolled.steps)
        is IntoViewResult.StillScrolledOut -> TargetPoint.Refused(stillScrolledOutError(scrolled.steps))
        is IntoViewResult.Stopped -> TargetPoint.Refused(scrolled.error)
    }

private fun pointWithScrolledSteps(
    point: TargetPoint,
    steps: Int,
): TargetPoint =
    when (point) {
        is TargetPoint.Pointed -> point.copy(scrolledSteps = steps)
        TargetPoint.ScrolledOut -> TargetPoint.Refused(stillScrolledOutError(steps))
        else -> point
    }

private fun pairWithScrolledSteps(
    pair: TargetPair,
    steps: Int,
): TargetPair {
    if (pair !is TargetPair.Pointed) return pair
    return pair.copy(scrolledSteps = steps)
}

private fun stillScrolledOutPair(steps: Int): TargetPair = TargetPair.Refused(stillScrolledOutError(steps))

private fun withoutWait(request: PointerPairRequest): PointerPairRequest =
    request.copy(targetWait = request.targetWait.copy(waitMs = NO_TARGET_WAIT_MS))
