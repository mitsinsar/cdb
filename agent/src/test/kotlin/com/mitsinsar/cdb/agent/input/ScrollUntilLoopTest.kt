package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.Component
import java.awt.Point
import java.util.concurrent.TimeUnit

private const val TARGET_TEXT = "Line 28"
private const val PANE_TEXT = "Pane"
private const val OUT_OF_VIEW_Y = 200.0
private const val IN_VIEW_Y = 40.0
private const val PASSED_ABOVE_Y = -60.0
private const val PASSED_BELOW_Y = 120.0
private const val LINE_WIDTH = 50.0
private const val LINE_HEIGHT = 20.0
private const val STEPS_BEFORE_STOP = 2
private val runTimeoutNanos = TimeUnit.SECONDS.toNanos(30)

class ScrollUntilLoopTest {
    private var nowNanos = 0L
    private val input = RecordedInput()

    @Test
    fun `keeps going when the line moves after the column seemed to stop`() {
        val stoppedReads = List(STEPS_BEFORE_STOP + 2) { paneReadWithLineAt(OUT_OF_VIEW_Y) }

        val outcome = scrollUntilOver(stoppedReads + paneReadWithLineAt(IN_VIEW_Y))

        val scrolledTo = (outcome as? Outcome.Success)?.result as? CommandResult.ScrolledTo
        assertEquals(TARGET_TEXT, scrolledTo?.node?.name, "Answered $outcome")
    }

    @Test
    fun `scrolls back when the line jumped past the pane in one step`() {
        val reads = listOf(OUT_OF_VIEW_Y, PASSED_ABOVE_Y, IN_VIEW_Y).map(::paneReadWithLineAt)

        val outcome = scrollUntilOver(reads)

        val scrolledTo = (outcome as? Outcome.Success)?.result as? CommandResult.ScrolledTo
        assertEquals(TARGET_TEXT, scrolledTo?.node?.name, "Answered $outcome")
        val rotations = input.preciseWheelRotations
        assertTrue(rotations.first() * rotations.last() < 0, "Wheel rotations $rotations")
    }

    @Test
    fun `halves the step each time it turns around past the line`() {
        val reads = listOf(OUT_OF_VIEW_Y, PASSED_ABOVE_Y, PASSED_BELOW_Y, IN_VIEW_Y).map(::paneReadWithLineAt)

        scrollUntilOver(reads)

        assertEquals(listOf(1.0, -0.5, 0.25), input.preciseWheelRotations)
    }

    @Test
    fun `reports the end of the list when nothing moves while it checks again`() {
        val outcome = scrollUntilOver(listOf(paneReadWithLineAt(OUT_OF_VIEW_Y)))

        val notFound = (outcome as? Outcome.Failure)?.error as? AgentError.NotFound
        assertEquals(NotFoundReason.END_OF_SCROLL, notFound?.reason, "Answered $outcome")
        assertEquals(STEPS_BEFORE_STOP, input.wheelCount)
    }

    private fun scrollUntilOver(reads: List<WindowRead>): Outcome {
        val edtTreeReader =
            EdtTreeReader(
                EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
                ScriptedTreeReader(reads),
                FocusAnnouncementRetry({ 0L }, { }),
            )
        val recompositionWait = RecompositionWait({ RecomposerRead.Unavailable }, { 0L }, { })
        val targetWait = TargetWait({ nowNanos }, { nanos -> nowNanos += nanos })
        val sightReader = ScrollSightReader(edtTreeReader, targetWait, { nowNanos })
        val loop = ScrollUntilLoop(sightReader, WheelSteps(input.events, recompositionWait, { 1.0 }), { nowNanos })
        val pane = ScrolledPane(PointerTarget(object : Component() {}, Point(0, 0)), Bounds(0.0, 0.0, 100.0, 100.0))
        return loop.scroll(ScrollRun(scrollUntilLine(), pane, ClientLink { false }, nowNanos + runTimeoutNanos))
    }

    private fun scrollUntilLine(): Command.ScrollUntil =
        Command.ScrollUntil(
            target = exactText(TARGET_TEXT),
            container = exactText(PANE_TEXT),
            window = null,
            direction = ScrollDirection.DOWN,
            maxSteps = SCROLL_UNTIL_DEFAULT_MAX_STEPS,
            timeoutMs = TimeUnit.NANOSECONDS.toMillis(runTimeoutNanos),
        )

    private fun paneReadWithLineAt(lineY: Double): WindowRead {
        val line = namedNode(TARGET_TEXT).withBounds(Bounds(0.0, lineY, LINE_WIDTH, LINE_HEIGHT))
        return completeReadOf(scrollPane(paneViewport, line))
    }
}
