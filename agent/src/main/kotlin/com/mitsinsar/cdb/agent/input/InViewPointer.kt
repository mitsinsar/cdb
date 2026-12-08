package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.DRAG_ENDS
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.SCROLL_TO_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.WindowSelector

internal class InViewPointer(
    private val edtTargetPointer: EdtTargetPointer,
    private val scrollIntoView: ScrollIntoView,
) {
    val timeoutMessage: String get() = edtTargetPointer.timeoutMessage

    fun point(request: PointerRequest): EdtOutcome<TargetPoint> {
        if (!request.scrollIntoView) return edtTargetPointer.point(request)
        return when (val found = edtTargetPointer.pointOrScroll(request)) {
            is EdtOutcome.Done -> EdtOutcome.Done(pointFound(found.value, request))
            EdtOutcome.TimedOut -> EdtOutcome.TimedOut
            is EdtOutcome.Failed -> found
        }
    }

    fun pointOnce(request: PointerRequest): Pointing {
        if (!request.scrollIntoView) return Pointing.Final(targetPointOf(edtTargetPointer.pointOnce(request)))
        return when (val outcome = edtTargetPointer.pointOnceOrScroll(request)) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> Pointing.Final(TargetPoint.Abandoned)
            is EdtOutcome.Failed -> Pointing.Final(TargetPoint.Refused(agentErrorOf(outcome.error)))
        }
    }

    fun scrollToTarget(request: PointerRequest): IntoViewResult =
        scrollIntoView.scroll(
            intoViewRequest(PickedTarget(request.target, request.pick), request.window, request.targetWait),
        )

    fun pointPair(request: PointerPairRequest): EdtOutcome<TargetPair> {
        if (!request.scrollIntoView) return edtTargetPointer.pointPair(request)
        return when (val found = edtTargetPointer.pointPairOrScroll(request)) {
            is EdtOutcome.Done -> EdtOutcome.Done(pairFound(found.value, withoutWait(request)))
            EdtOutcome.TimedOut -> EdtOutcome.TimedOut
            is EdtOutcome.Failed -> found
        }
    }

    private fun pointFound(
        pointing: Pointing,
        request: PointerRequest,
    ): TargetPoint =
        when (pointing) {
            is Pointing.Final -> {
                pointing.point
            }

            Pointing.NeedsScroll -> {
                pointAfterScrolling(scrollToTarget(request), request.targetWait.client) { pick ->
                    pointOnce(request.copy(pick = pick))
                }
            }
        }

    private fun pairFound(
        pointing: PairPointing,
        request: PointerPairRequest,
    ): TargetPair =
        when (pointing) {
            is PairPointing.Final -> pointing.pair
            is PairPointing.NeedsScroll -> pairAfterScrolling(request, pointing, PairScrolling())
        }

    private tailrec fun pairAfterScrolling(
        request: PointerPairRequest,
        scrolledOut: PairPointing.NeedsScroll,
        scrolling: PairScrolling,
    ): TargetPair {
        if (scrolling.scrolledEnds == DRAG_ENDS) return stillScrolledOutPair(scrolling.steps)
        val scrolled =
            when (val result = scrollEnd(request, scrolledOut.end)) {
                is IntoViewResult.InView -> result
                is IntoViewResult.StillScrolledOut -> return stillScrolledOutPair(scrolling.steps + result.steps)
                is IntoViewResult.Stopped -> return TargetPair.Refused(result.error)
            }
        val steps = scrolling.steps + scrolled.steps
        if (hasClientLeftAfterScrolling(scrolled, request.targetWait.client)) {
            return TargetPair.Refused(clientLeftScrollingError(steps))
        }
        val held = request.copy(ends = endsHolding(request.ends, scrolledOut.end, scrolled.pick))
        return when (val pair = pairOnce(held)) {
            is PairPointing.Final -> {
                pairWithScrolledSteps(pair.pair, steps)
            }

            is PairPointing.NeedsScroll -> {
                pairAfterScrolling(
                    held,
                    pair,
                    PairScrolling(
                        steps,
                        scrolling.scrolledEnds + 1,
                    ),
                )
            }
        }
    }

    private fun scrollEnd(
        request: PointerPairRequest,
        end: PickedTarget,
    ): IntoViewResult = scrollIntoView.scroll(intoViewRequest(end, request.window, request.targetWait))

    private fun pairOnce(request: PointerPairRequest): PairPointing =
        when (val outcome = edtTargetPointer.pointPairOrScroll(request)) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> PairPointing.Final(TargetPair.Abandoned)
            is EdtOutcome.Failed -> PairPointing.Final(TargetPair.Refused(agentErrorOf(outcome.error)))
        }

    private fun intoViewRequest(
        target: PickedTarget,
        window: WindowSelector?,
        targetWait: TargetWaitRequest,
    ): ScrollIntoViewRequest =
        ScrollIntoViewRequest(target.target, window, SCROLL_TO_DEFAULT_MAX_STEPS, targetWait.client, target.pick)

    private data class PairScrolling(
        val steps: Int = 0,
        val scrolledEnds: Int = 0,
    )
}

internal fun pointAfterScrolling(
    scrolled: IntoViewResult,
    client: ClientLink,
    point: (MatchPick) -> Pointing,
): TargetPoint =
    when (scrolled) {
        is IntoViewResult.InView -> pointInView(scrolled, client, point)
        is IntoViewResult.StillScrolledOut -> TargetPoint.Refused(stillScrolledOutError(scrolled.steps))
        is IntoViewResult.Stopped -> TargetPoint.Refused(scrolled.error)
    }

// A slow scroll can outlive the client's read; pressing after it reported a timeout would act behind its back.
private fun pointInView(
    inView: IntoViewResult.InView,
    client: ClientLink,
    point: (MatchPick) -> Pointing,
): TargetPoint {
    if (hasClientLeftAfterScrolling(inView, client)) return TargetPoint.Refused(clientLeftScrollingError(inView.steps))
    return pointedAfterScrolling(point(inView.pick), inView.steps)
}

private fun pointedAfterScrolling(
    pointing: Pointing,
    steps: Int,
): TargetPoint =
    when (pointing) {
        is Pointing.Final -> pointWithScrolledSteps(answerAfterWait(pointing.point), steps)
        Pointing.NeedsScroll -> TargetPoint.Refused(stillScrolledOutError(steps))
    }

private fun pointWithScrolledSteps(
    point: TargetPoint,
    steps: Int,
): TargetPoint {
    if (point !is TargetPoint.Pointed) return point
    return point.copy(scrolledSteps = steps)
}

private fun pairWithScrolledSteps(
    pair: TargetPair,
    steps: Int,
): TargetPair {
    if (pair !is TargetPair.Pointed) return pair
    return pair.copy(scrolledSteps = steps)
}

private fun targetPointOf(outcome: EdtOutcome<TargetPoint>): TargetPoint =
    when (outcome) {
        is EdtOutcome.Done -> outcome.value
        EdtOutcome.TimedOut -> TargetPoint.Abandoned
        is EdtOutcome.Failed -> TargetPoint.Refused(agentErrorOf(outcome.error))
    }

private fun stillScrolledOutPair(steps: Int): TargetPair = TargetPair.Refused(stillScrolledOutError(steps))

private fun withoutWait(request: PointerPairRequest): PointerPairRequest =
    request.copy(targetWait = request.targetWait.copy(waitMs = NO_TARGET_WAIT_MS))

private fun endsHolding(
    ends: PointerEnds,
    scrolledEnd: PickedTarget,
    pick: MatchPick,
): PointerEnds = PointerEnds(heldIfScrolled(ends.from, scrolledEnd, pick), heldIfScrolled(ends.to, scrolledEnd, pick))

private fun heldIfScrolled(
    end: PickedTarget,
    scrolledEnd: PickedTarget,
    pick: MatchPick,
): PickedTarget {
    if (end != scrolledEnd) return end
    return end.copy(pick = pick)
}
