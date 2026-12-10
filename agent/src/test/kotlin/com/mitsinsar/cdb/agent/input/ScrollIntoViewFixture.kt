package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.isScrolledOut
import java.awt.AWTEvent
import java.awt.Component
import java.awt.EventQueue
import java.awt.Window
import java.awt.event.MouseEvent
import java.awt.event.MouseWheelEvent
import java.awt.Point as AwtPoint

private const val ROW_X = 10.0
private const val ROW_WIDTH = 50.0
private const val ROW_HEIGHT = 20.0

internal val paneViewport = Bounds(x = 0.0, y = 0.0, width = 100.0, height = 100.0)

internal class RecordedInput {
    private val posted = mutableListOf<AWTEvent>()
    private val queue =
        object : EventQueue() {
            override fun postEvent(event: AWTEvent) {
                posted.add(event)
            }
        }
    val events = PointerEvents({ queue }, nowMillis = { 0L })

    val wheelCount: Int get() = posted.count { event -> event is MouseWheelEvent }

    val preciseWheelRotations: List<Double> get() =
        posted.filterIsInstance<MouseWheelEvent>().map(
            MouseWheelEvent::getPreciseWheelRotation,
        )

    val pressCount: Int get() = posted.count { event -> event.id == MouseEvent.MOUSE_PRESSED }
}

internal val paneAimAtComponent = PaneAim { EdtOutcome.Done(PointerTarget(object : Component() {}, AwtPoint(0, 0))) }

internal fun scrollIntoViewOver(
    treeReader: TreeReader,
    input: RecordedInput,
    edtRunner: EdtRunner = EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
): ScrollIntoView {
    val edtTreeReader = EdtTreeReader(edtRunner, treeReader, FocusAnnouncementRetry({ 0L }, { }))
    val recompositionWait = RecompositionWait({ RecomposerRead.Unavailable }, { 0L }, { })
    return ScrollIntoView(
        instantSightReader(edtTreeReader),
        paneAimAtComponent,
        WheelSteps(input.events, recompositionWait, { 1.0 }),
    )
}

private fun instantSightReader(edtTreeReader: EdtTreeReader): IntoViewSightReader {
    var nowNanos = 0L
    return IntoViewSightReader(edtTreeReader, TargetWait({ nowNanos }, { nanos -> nowNanos += nanos }), { nowNanos })
}

internal fun saveRowAt(rowY: Double): UiNode {
    val bounds = Bounds(ROW_X, rowY, ROW_WIDTH, ROW_HEIGHT)
    val row = namedNode("Save").withBounds(bounds)
    if (!isScrolledOut(bounds, paneViewport)) return row
    return row.copy(states = row.states - NodeState.SHOWING + NodeState.SCROLLED_OUT)
}

internal fun paneReadWithSaveAt(rowY: Double): WindowRead = completeReadOf(scrollPane(paneViewport, saveRowAt(rowY)))

internal fun paneReadWithSavesAt(vararg rowYs: Double): WindowRead =
    completeReadOf(scrollPane(paneViewport, *rowYs.map(::saveRowAt).toTypedArray()))

internal fun inViewPointerOn(
    window: Window,
    treeReader: TreeReader,
    input: RecordedInput,
): InViewPointer = InViewPointer(edtTargetPointerOn(window, treeReader, input), scrollIntoViewOver(treeReader, input))

private fun edtTargetPointerOn(
    window: Window,
    treeReader: TreeReader,
    input: RecordedInput,
): EdtTargetPointer =
    EdtTargetPointer(
        EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
        TargetPointer(PointerPlanner(treeReader, noScreenMenuBars) { window }, input.events),
        PointingRetries(FocusAnnouncementRetry({ 0L }, { }), instantTargetWait()),
    )
