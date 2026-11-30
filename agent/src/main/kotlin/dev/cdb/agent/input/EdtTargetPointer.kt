package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRun
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.tree.FocusAnnouncementRetry
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector

internal class EdtTargetPointer(
    private val edtRunner: EdtRunner,
    private val targetPointer: TargetPointer,
    private val announcementRetry: FocusAnnouncementRetry,
) {
    val timeoutMessage: String get() = edtRunner.timeoutMessage

    fun point(request: PointerRequest): EdtOutcome<TargetPoint> =
        pointOnEdt { run -> targetPointer.point(request, run) }

    fun pointPair(request: PointerPairRequest): EdtOutcome<TargetPair> =
        announcementRetry.readAfterAnnouncement(
            { edtRunner.run { run -> targetPointer.pointPair(request, run) } },
            ::isPairDuringAnnouncement,
        )

    fun pointAtWindowCentre(
        window: WindowSelector?,
        gesture: PointerGesture,
    ): EdtOutcome<TargetPoint> = pointOnEdt { run -> targetPointer.pointAtWindowCentre(window, gesture, run) }

    fun pointAtContainer(
        container: TapTarget?,
        window: WindowSelector?,
    ): EdtOutcome<TargetPoint> {
        if (container == null) return pointAtWindowCentre(window, POINT_ONLY_GESTURE)
        return point(PointerRequest(container, window, POINT_ONLY_GESTURE))
    }

    private fun pointOnEdt(pointing: (EdtRun) -> TargetPoint): EdtOutcome<TargetPoint> =
        announcementRetry.readAfterAnnouncement({ edtRunner.run(pointing) }, ::isDuringAnnouncement)

    private fun isDuringAnnouncement(outcome: EdtOutcome<TargetPoint>): Boolean =
        (outcome as? EdtOutcome.Done)?.value == TargetPoint.FocusBeingAnnounced

    private fun isPairDuringAnnouncement(outcome: EdtOutcome<TargetPair>): Boolean =
        (outcome as? EdtOutcome.Done)?.value == TargetPair.FocusBeingAnnounced
}
