package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.tree.FocusAnnouncementRetry
import dev.cdb.protocol.request.Command

internal class EdtTargetClicker(
    private val edtRunner: EdtRunner,
    private val targetClicker: TargetClicker,
    private val announcementRetry: FocusAnnouncementRetry,
) {
    val timeoutMessage: String get() = edtRunner.timeoutMessage

    fun click(tap: Command.Tap): EdtOutcome<TargetClick> =
        announcementRetry.readAfterAnnouncement({ clickOnEdt(tap) }, ::isDuringAnnouncement)

    private fun clickOnEdt(tap: Command.Tap): EdtOutcome<TargetClick> =
        edtRunner.run { run -> targetClicker.click(tap, run) }

    private fun isDuringAnnouncement(outcome: EdtOutcome<TargetClick>): Boolean =
        (outcome as? EdtOutcome.Done)?.value == TargetClick.FocusBeingAnnounced
}
