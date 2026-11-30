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
        pointOnEdt(TargetPoint.FocusBeingAnnounced) { run -> targetPointer.point(request, run) }

    fun pointPair(request: PointerPairRequest): EdtOutcome<TargetPair> =
        pointOnEdt(TargetPair.FocusBeingAnnounced) { run -> targetPointer.pointPair(request, run) }

    fun pointAtWindowCentre(
        window: WindowSelector?,
        gesture: PointerGesture,
    ): EdtOutcome<TargetPoint> =
        pointOnEdt(TargetPoint.FocusBeingAnnounced) { run -> targetPointer.pointAtWindowCentre(window, gesture, run) }

    fun pointAtContainer(
        container: TapTarget?,
        window: WindowSelector?,
    ): EdtOutcome<TargetPoint> {
        if (container == null) return pointAtWindowCentre(window, POINT_ONLY_GESTURE)
        return point(PointerRequest(container, window, POINT_ONLY_GESTURE))
    }

    private fun <T> pointOnEdt(
        announcing: T,
        pointing: (EdtRun) -> T,
    ): EdtOutcome<T> =
        announcementRetry.readAfterAnnouncement({ edtRunner.run(pointing) }) { outcome ->
            (outcome as? EdtOutcome.Done)?.value == announcing
        }
}
