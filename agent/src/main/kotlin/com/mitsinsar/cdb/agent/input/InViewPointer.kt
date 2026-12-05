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
        scrollIntoView.scroll(intoViewRequest(request.target, request.window, request.targetWait))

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
            is Pointing.Final -> pointing.point
            Pointing.NeedsScroll -> pointAfterScrolling(scrollToTarget(request)) { pointOnce(request) }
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
        if (scrolling.scrolledEnds == ENDS_OF_A_PAIR) return stillScrolledOutPair(scrolling.steps)
        val scrolled = scrollIntoView.scroll(intoViewRequest(scrolledOut.end, request.window, request.targetWait))
        val steps =
            when (scrolled) {
                is IntoViewResult.InView -> scrolling.steps + scrolled.steps
                is IntoViewResult.StillScrolledOut -> return stillScrolledOutPair(scrolling.steps + scrolled.steps)
                is IntoViewResult.Stopped -> return TargetPair.Refused(scrolled.error)
            }
        return when (val pair = pairOnce(request)) {
            is PairPointing.Final -> {
                pairWithScrolledSteps(pair.pair, steps)
            }

            is PairPointing.NeedsScroll -> {
                pairAfterScrolling(
                    request,
                    pair,
                    PairScrolling(
                        steps,
                        scrolling.scrolledEnds + 1,
                    ),
                )
            }
        }
    }

    private fun pairOnce(request: PointerPairRequest): PairPointing =
        when (val outcome = edtTargetPointer.pointPairOrScroll(request)) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> PairPointing.Final(TargetPair.Abandoned)
            is EdtOutcome.Failed -> PairPointing.Final(TargetPair.Refused(agentErrorOf(outcome.error)))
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
    point: () -> Pointing,
): TargetPoint =
    when (scrolled) {
        is IntoViewResult.InView -> pointedAfterScrolling(point(), scrolled.steps)
        is IntoViewResult.StillScrolledOut -> TargetPoint.Refused(stillScrolledOutError(scrolled.steps))
        is IntoViewResult.Stopped -> TargetPoint.Refused(scrolled.error)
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
