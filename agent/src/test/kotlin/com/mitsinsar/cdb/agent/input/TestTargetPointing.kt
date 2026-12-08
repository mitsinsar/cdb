package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.tree.UiNode
import java.awt.EventQueue

internal const val TEST_TARGET_WAIT_MS = 1_000L

internal class ScriptedTreeReader(
    private val reads: List<WindowRead>,
) : TreeReader {
    var readCount = 0
        private set

    override fun readWindows(
        selector: WindowSelector?,
        answerDeadlineNanos: Long,
    ): WindowRead {
        val read = reads[minOf(readCount, reads.lastIndex)]
        readCount++
        return read
    }
}

internal fun instantTargetWait(): TargetWait {
    var nowNanos = 0L
    return TargetWait(nanoTime = { nowNanos }, sleepNanos = { nanos -> nowNanos += nanos })
}

internal val noScreenMenuBars = ScreenMenuBars { false }

internal val noShowingWindows = ShowingWindows { null }

internal fun edtTargetPointerOver(
    treeReader: TreeReader,
    screenMenuBars: ScreenMenuBars = noScreenMenuBars,
): EdtTargetPointer {
    val events = PointerEvents({ EventQueue() }, nowMillis = { 0L })
    return EdtTargetPointer(
        EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
        TargetPointer(PointerPlanner(treeReader, screenMenuBars, noShowingWindows), events),
        PointingRetries(FocusAnnouncementRetry({ 0L }, { }), instantTargetWait()),
    )
}

internal fun inViewPointerOver(
    treeReader: TreeReader,
    screenMenuBars: ScreenMenuBars = noScreenMenuBars,
): InViewPointer =
    InViewPointer(edtTargetPointerOver(treeReader, screenMenuBars), scrollIntoViewOver(treeReader, RecordedInput()))

internal fun settledClickOver(
    treeReader: TreeReader,
    recompositionWait: RecompositionWait,
    screenMenuBars: ScreenMenuBars = noScreenMenuBars,
): SettledClick = SettledClick(inViewPointerOver(treeReader, screenMenuBars), recompositionWait, instantTargetWait())

internal fun focusOwnerOver(treeReader: TreeReader): FocusOwner {
    val recompositionWait = RecompositionWait({ RecomposerRead.Unavailable }, System::nanoTime, sleepNanos = {})
    return FocusOwner(
        FocusSources(EdtRunner(EDT_TIMEOUT_MS, System::nanoTime), treeReader, instantTargetWait()),
        settledClickOver(treeReader, recompositionWait),
    )
}

internal fun completeReadOf(vararg nodes: UiNode): WindowRead =
    WindowRead.Windows(listOf(windowOf(*nodes)), hasTestTags = true, isComplete = true, isFocusBeingAnnounced = false)

internal fun exactText(text: String): TapTarget = TapTarget.ByText(text, TextMatch.EXACT, index = null)

internal fun markOn(node: UiNode): TapTarget =
    TapTarget.ByMark(1, MarkedElement(node.role, node.name, node.testTag, node.windowIndex, node.bounds))

internal val continueButton: UiNode = namedNode("Continue")
