package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRun
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.maskWindow
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal data class CapturedTree(
    val tree: WindowTree?,
    val isComplete: Boolean,
    val isFocusBeingAnnounced: Boolean,
)

internal class TreeCapture(
    private val edtRunner: EdtRunner,
    private val treeReader: TreeReader,
    private val announcementRetry: FocusAnnouncementRetry,
) {
    val timeoutMessage: String get() = edtRunner.timeoutMessage

    fun runAfterAnnouncement(step: (EdtRun) -> WindowShot): EdtOutcome<WindowShot> =
        announcementRetry.readAfterAnnouncement({ edtRunner.run(step) }, ::isDuringAnnouncement)

    fun readWindow(
        index: Int,
        run: EdtRun,
    ): CapturedTree = capturedTreeOf(treeReader.readWindows(WindowSelector.ByIndex(index), run.deadlineNanos))
}

private fun capturedTreeOf(read: WindowRead): CapturedTree =
    when (read) {
        is WindowRead.Windows -> {
            capturedTreeOf(read)
        }

        is WindowRead.NoWindowMatches -> {
            CapturedTree(tree = null, isComplete = false, isFocusBeingAnnounced = false)
        }
    }

private fun capturedTreeOf(read: WindowRead.Windows): CapturedTree =
    CapturedTree(
        tree = read.windows.firstOrNull()?.let(::maskWindow),
        isComplete = read.isComplete && !read.isFocusBeingAnnounced,
        isFocusBeingAnnounced = read.isFocusBeingAnnounced,
    )

private fun isDuringAnnouncement(outcome: EdtOutcome<WindowShot>): Boolean =
    (outcome as? EdtOutcome.Done)?.value?.capturedTree?.isFocusBeingAnnounced == true
