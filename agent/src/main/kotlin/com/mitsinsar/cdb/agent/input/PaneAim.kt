package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRunner

internal fun interface PaneAim {
    fun aim(panePoint: PanePoint): EdtOutcome<PointerTarget?>
}

internal class EdtPaneAim(
    private val edtRunner: EdtRunner,
    private val events: PointerEvents,
    private val showingWindows: ShowingWindows,
) : PaneAim {
    override fun aim(panePoint: PanePoint): EdtOutcome<PointerTarget?> = edtRunner.run { aimOnEdt(panePoint) }

    private fun aimOnEdt(panePoint: PanePoint): PointerTarget? {
        val window = showingWindows.showingWindow(panePoint.windowIndex) ?: return null
        return events.resolve(window, panePoint.viewport.center)
    }
}
