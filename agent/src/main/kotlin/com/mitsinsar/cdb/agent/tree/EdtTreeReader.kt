package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.protocol.request.WindowSelector

internal class EdtTreeReader(
    private val edtRunner: EdtRunner,
    private val treeReader: TreeReader,
    private val announcementRetry: FocusAnnouncementRetry,
) {
    val timeoutMessage: String get() = edtRunner.timeoutMessage

    fun read(selector: WindowSelector?): EdtOutcome<WindowRead> =
        announcementRetry.readAfterAnnouncement({ readOnEdt(selector) }, ::isDuringAnnouncement)

    private fun readOnEdt(selector: WindowSelector?): EdtOutcome<WindowRead> =
        edtRunner.run { run -> treeReader.readWindows(selector, run.deadlineNanos) }

    private fun isDuringAnnouncement(outcome: EdtOutcome<WindowRead>): Boolean =
        ((outcome as? EdtOutcome.Done)?.value as? WindowRead.Windows)?.isFocusBeingAnnounced == true
}
