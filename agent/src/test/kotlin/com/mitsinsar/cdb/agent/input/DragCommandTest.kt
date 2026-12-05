package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_WAIT_POLL_MS
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_STEPS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_VIA_POINTS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.tree.Point
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.awt.EventQueue

private const val BELOW_PANE_Y = 300.0
private const val FURTHER_BELOW_PANE_Y = 400.0

class DragCommandTest {
    private var hasReadTree = false
    private val treeReader =
        TreeReader { _, _ ->
            hasReadTree = true
            error("The tree must not be read for a refused drag")
        }
    private val events = PointerEvents({ EventQueue() }, { 0L })
    private val command = DragCommand(inViewPointerOver(treeReader), DragSteps(events) { })
    private val missingEndRead = completeReadOf(namedNode("Car"))

    @Test
    fun `refuses the drag without pointing when it has zero steps`() {
        val outcome = command.handle(dragOf(steps = 0, DRAG_DEFAULT_DURATION_MS), ClientLink { false })

        assertEquals(Outcome.Failure(AgentError.BadRequest("Dragging in 0 steps is outside 1..200 steps")), outcome)
        assertFalse(hasReadTree)
    }

    @Test
    fun `refuses the drag without pointing when the duration is past the limit`() {
        val outcome = command.handle(dragOf(DRAG_DEFAULT_STEPS, DRAG_MAX_DURATION_MS + 1), ClientLink { false })

        val expected = AgentError.BadRequest("Dragging over 30001 ms is outside 0..30000 ms")
        assertEquals(Outcome.Failure(expected), outcome)
        assertFalse(hasReadTree)
    }

    @Test
    fun `refuses too many via points`() {
        val via = List(DRAG_MAX_VIA_POINTS + 1) { index -> Point(index.toDouble(), 1.0) }

        val outcome = command.handle(dragOf(DRAG_MAX_STEPS, DRAG_DEFAULT_DURATION_MS, via), ClientLink { false })

        val expected = AgentError.BadRequest("Dragging through 21 via points is more than 20")
        assertEquals(Outcome.Failure(expected), outcome)
        assertFalse(hasReadTree)
    }

    @Test
    fun `refuses fewer steps than segments`() {
        val via = listOf(Point(1.0, 5.0), Point(5.0, 5.0), Point(5.0, 1.0))

        val outcome = command.handle(dragOf(steps = 3, DRAG_DEFAULT_DURATION_MS, via), ClientLink { false })

        val expected = AgentError.BadRequest("Dragging in 3 steps is fewer than the 4 segments of the path")
        assertEquals(Outcome.Failure(expected), outcome)
        assertFalse(hasReadTree)
    }

    @Test
    fun `waits once for both drag ends`() {
        val reader = ScriptedTreeReader(listOf(missingEndRead))
        val waitingCommand = DragCommand(inViewPointerOver(reader), DragSteps(events) { })

        val outcome = waitingCommand.handle(dragBetween(exactText("Card"), exactText("Bin")), ClientLink { false })

        assertEquals(Outcome.Failure(AgentError.NotFound(listOf("Car"))), outcome)
        assertEquals(TEST_TARGET_WAIT_MS / DEFAULT_WAIT_POLL_MS + 1, reader.readCount.toLong())
    }

    @Test
    fun `does not wait when a drag end is a marked element`() {
        val reader = ScriptedTreeReader(listOf(missingEndRead))
        val waitingCommand = DragCommand(inViewPointerOver(reader), DragSteps(events) { })

        waitingCommand.handle(dragBetween(exactText("Card"), markOn(continueButton)), ClientLink { false })

        assertEquals(1, reader.readCount)
    }

    @Test
    fun `answers still scrolled out when a drag end cannot be brought into view`() {
        val scrolledOutBin = saveRowAt(FURTHER_BELOW_PANE_Y).copy(name = "Bin")
        val read = completeReadOf(scrollPane(paneViewport, saveRowAt(BELOW_PANE_Y), scrolledOutBin))
        val command = DragCommand(inViewPointerOver(ScriptedTreeReader(listOf(read))), DragSteps(events) { })

        val outcome = command.handle(dragBetween(exactText("Save"), exactText("Bin")), ClientLink { false })

        assertEquals(Outcome.Failure(stillScrolledOutError(1)), outcome)
    }

    private fun dragBetween(
        from: TapTarget,
        to: TapTarget,
    ) = Command.Drag(
        from,
        to,
        window = null,
        DRAG_DEFAULT_STEPS,
        DRAG_DEFAULT_DURATION_MS,
        targetWaitMs = TEST_TARGET_WAIT_MS,
    )

    private fun dragOf(
        steps: Int,
        durationMs: Long,
        via: List<Point> = emptyList(),
    ) = Command.Drag(TapTarget.At(1.0, 1.0), TapTarget.At(2.0, 2.0), window = null, steps, durationMs, via)
}
