package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.awt.AWTEvent
import java.awt.Component
import java.awt.EventQueue
import java.awt.event.InputEvent
import java.awt.event.MouseEvent
import java.awt.Point as AwtPoint

private const val FIXED_TIME_MILLIS = 1_000L
private const val DURATION_MS = 300L
private const val STEPS_BEFORE_DISCONNECT = 2

class DragStepsTest {
    private val posted = mutableListOf<AWTEvent>()
    private val queue =
        object : EventQueue() {
            override fun postEvent(event: AWTEvent) {
                posted.add(event)
            }
        }
    private val events = PointerEvents({ queue }, { FIXED_TIME_MILLIS })
    private val pointer = PointerTarget(object : Component() {}, AwtPoint(0, 0))
    private val path = listOf(AwtPoint(10, 0), AwtPoint(20, 0), AwtPoint(30, 0))
    private val motion = DragMotion(listOf(path.last()), path.size, DURATION_MS)
    private val stayingClient = ClientLink { false }

    @Test
    fun `drags along the path then releases at its end`() {
        val slept = mutableListOf<Long>()

        val result = DragSteps(events, recordingSleep(slept)).dragThenRelease(pointer, motion, stayingClient)

        assertEquals(DragResult.Dropped, result)
        assertEquals(DURATION_MS, slept.sum())
        assertEquals(path.map { point -> MouseEvent.MOUSE_DRAGGED to point } + released(path.last()), postedMoves())
    }

    @Test
    fun `holds the primary button down while dragging`() {
        DragSteps(events, recordingSleep(mutableListOf())).dragThenRelease(pointer, motion, stayingClient)

        val drags = mouseEvents().filter { event -> event.id == MouseEvent.MOUSE_DRAGGED }
        assertEquals(List(path.size) { InputEvent.BUTTON1_DOWN_MASK }, drags.map { event -> event.modifiersEx })
    }

    @Test
    fun `releases at the last point reached when the client disconnects`() {
        val leavingClient = ClientLink { postedMoves().size >= STEPS_BEFORE_DISCONNECT }
        val steps = DragSteps(events, recordingSleep(mutableListOf()))

        val result = steps.dragThenRelease(pointer, motion, leavingClient)

        assertEquals(DragResult.ClientLeft, result)
        assertEquals(released(path[STEPS_BEFORE_DISCONNECT - 1]), postedMoves().last())
        assertEquals(STEPS_BEFORE_DISCONNECT + 1, postedMoves().size)
    }

    @Test
    fun `releases where it started when sleeping throws`() {
        val failingSleep: (Long) -> Unit = { throw InterruptedException("stopped") }

        assertThrows<InterruptedException> {
            DragSteps(events, failingSleep).dragThenRelease(pointer, motion, stayingClient)
        }

        assertEquals(listOf(released(pointer.location)), postedMoves())
    }

    @Test
    fun `moves through the via points in order`() {
        val throughCorner = DragMotion(listOf(AwtPoint(10, 0), AwtPoint(10, 10)), steps = 2, DURATION_MS)

        DragSteps(events, recordingSleep(mutableListOf())).dragThenRelease(pointer, throughCorner, stayingClient)

        val moves = postedMoves().filter { (id, _) -> id == MouseEvent.MOUSE_DRAGGED }.map { (_, point) -> point }
        assertEquals(listOf(AwtPoint(10, 0), AwtPoint(10, 10)), moves)
    }

    @Test
    fun `releases after a path`() {
        val throughCorner = DragMotion(listOf(AwtPoint(10, 0), AwtPoint(10, 10)), steps = 2, DURATION_MS)

        DragSteps(events, recordingSleep(mutableListOf())).dragThenRelease(pointer, throughCorner, stayingClient)

        assertEquals(released(AwtPoint(10, 10)), postedMoves().last())
    }

    private fun recordingSleep(slept: MutableList<Long>): (Long) -> Unit = { millis -> slept.add(millis) }

    private fun released(point: AwtPoint): Pair<Int, AwtPoint> = MouseEvent.MOUSE_RELEASED to point

    private fun mouseEvents(): List<MouseEvent> = posted.filterIsInstance<MouseEvent>()

    private fun postedMoves(): List<Pair<Int, AwtPoint>> = mouseEvents().map { event -> event.id to event.point }
}
