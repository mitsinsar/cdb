package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRun
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.canWaitFor

internal data class PointingRetries(
    val announcementRetry: FocusAnnouncementRetry,
    val targetWait: TargetWait,
)

internal class EdtTargetPointer(
    private val edtRunner: EdtRunner,
    private val targetPointer: TargetPointer,
    private val retries: PointingRetries,
) {
    val timeoutMessage: String get() = edtRunner.timeoutMessage

    fun point(request: PointerRequest): EdtOutcome<TargetPoint> {
        val pointing = { pointOnce(request) }
        if (!canWaitFor(request.target)) return answeredAfterWait(pointing())
        return answeredAfterWait(readUntilFound(request.targetWait, pointing, ::isWaitablePointMiss))
    }

    fun pointOnce(request: PointerRequest): EdtOutcome<TargetPoint> =
        pointOnEdt(TargetPoint.FocusBeingAnnounced) { run -> targetPointer.point(request, run) }

    fun pointOrScroll(request: PointerRequest): EdtOutcome<Pointing> {
        val pointing = { pointOnceOrScroll(request) }
        if (!canWaitFor(request.target)) return pointingAfterWait(pointing())
        return pointingAfterWait(readUntilFound(request.targetWait, pointing, ::isWaitablePointingMiss))
    }

    fun pointOnceOrScroll(request: PointerRequest): EdtOutcome<Pointing> =
        pointOnEdt(Pointing.Final(TargetPoint.FocusBeingAnnounced)) { run -> targetPointer.pointOrScroll(request, run) }

    fun pointPairOrScroll(request: PointerPairRequest): EdtOutcome<PairPointing> {
        val pointing = {
            pointOnEdt(PairPointing.Final(TargetPair.FocusBeingAnnounced)) { run ->
                targetPointer.pointPairOrScroll(request, run)
            }
        }
        if (!canWaitForBoth(request.ends)) return pointing()
        return readUntilFound(request.targetWait, pointing, ::isWaitablePairPointingMiss)
    }

    fun pointPair(request: PointerPairRequest): EdtOutcome<TargetPair> {
        val pointing = { pointOnEdt(TargetPair.FocusBeingAnnounced) { run -> targetPointer.pointPair(request, run) } }
        if (!canWaitForBoth(request.ends)) return pointing()
        return readUntilFound(request.targetWait, pointing, ::isWaitablePairMiss)
    }

    fun pointAtWindowCentre(
        window: WindowSelector?,
        gesture: PointerGesture,
        targetWait: TargetWaitRequest,
    ): EdtOutcome<TargetPoint> {
        val pointing = {
            pointOnEdt(TargetPoint.FocusBeingAnnounced) { run ->
                targetPointer.pointAtWindowCentre(window, gesture, run)
            }
        }
        return readUntilFound(targetWait, pointing, ::isWaitablePointMiss)
    }

    fun pointAtContainer(
        container: TapTarget?,
        window: WindowSelector?,
        targetWait: TargetWaitRequest,
    ): EdtOutcome<TargetPoint> {
        if (container == null) return pointAtWindowCentre(window, POINT_ONLY_GESTURE, targetWait)
        return point(PointerRequest(container, window, POINT_ONLY_GESTURE, targetWait, scrollIntoView = false))
    }

    private fun <T> readUntilFound(
        targetWait: TargetWaitRequest,
        pointing: () -> EdtOutcome<T>,
        isWaitableResult: (T) -> Boolean,
    ): EdtOutcome<T> =
        retries.targetWait.readUntilFound(targetWait, pointing) { outcome ->
            outcome is EdtOutcome.Done && isWaitableResult(outcome.value)
        }

    private fun <T> pointOnEdt(
        announcing: T,
        pointing: (EdtRun) -> T,
    ): EdtOutcome<T> =
        retries.announcementRetry.readAfterAnnouncement({ edtRunner.run(pointing) }) { outcome ->
            (outcome as? EdtOutcome.Done)?.value == announcing
        }
}

private fun canWaitForBoth(ends: PointerEnds): Boolean = canWaitFor(ends.from.target) && canWaitFor(ends.to.target)
