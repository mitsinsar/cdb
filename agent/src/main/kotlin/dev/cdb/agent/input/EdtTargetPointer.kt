package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.tree.FocusAnnouncementRetry

internal class EdtTargetPointer(
    private val edtRunner: EdtRunner,
    private val targetPointer: TargetPointer,
    private val announcementRetry: FocusAnnouncementRetry,
) {
    val timeoutMessage: String get() = edtRunner.timeoutMessage

    fun point(request: PointerRequest): EdtOutcome<TargetPoint> =
        announcementRetry.readAfterAnnouncement({ pointOnEdt(request) }, ::isDuringAnnouncement)

    private fun pointOnEdt(request: PointerRequest): EdtOutcome<TargetPoint> =
        edtRunner.run { run -> targetPointer.point(request, run) }

    private fun isDuringAnnouncement(outcome: EdtOutcome<TargetPoint>): Boolean =
        (outcome as? EdtOutcome.Done)?.value == TargetPoint.FocusBeingAnnounced
}
