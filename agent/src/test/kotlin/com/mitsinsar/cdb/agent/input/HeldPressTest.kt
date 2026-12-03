package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.awt.AWTEvent
import java.awt.Component
import java.awt.EventQueue
import java.awt.event.MouseEvent
import java.awt.Point as AwtPoint

private const val FIXED_TIME_MILLIS = 1_000L
private const val HOLD_MS = 1_000L
private const val SLICES_BEFORE_DISCONNECT = 3

class HeldPressTest {
    private val posted = mutableListOf<AWTEvent>()
    private val queue =
        object : EventQueue() {
            override fun postEvent(event: AWTEvent) {
                posted.add(event)
            }
        }
    private val events = PointerEvents({ queue }, { FIXED_TIME_MILLIS })
    private val pointer = PointerTarget(object : Component() {}, AwtPoint(1, 1))
    private val stayingClient = ClientLink { false }

    @Test
    fun `releases after the hold`() {
        val slept = mutableListOf<Long>()

        val result = HeldPress(events, recordingSleep(slept)).holdThenRelease(pointer, HOLD_MS, stayingClient)

        assertEquals(HoldResult.Released, result)
        assertEquals(HOLD_MS, slept.sum())
        assertTrue(slept.all { slice -> slice <= HOLD_SLICE_MS }, "Slept in slices $slept")
        assertEquals(listOf(MouseEvent.MOUSE_RELEASED), postedIds())
    }

    @Test
    fun `releases early when the client disconnects`() {
        val slept = mutableListOf<Long>()
        val leavingClient = ClientLink { slept.size >= SLICES_BEFORE_DISCONNECT }

        val result = HeldPress(events, recordingSleep(slept)).holdThenRelease(pointer, HOLD_MS, leavingClient)

        assertEquals(HoldResult.ClientLeft, result)
        assertEquals(SLICES_BEFORE_DISCONNECT, slept.size)
        assertEquals(listOf(MouseEvent.MOUSE_RELEASED), postedIds())
    }

    @Test
    fun `releases when sleeping throws`() {
        val failingSleep: (Long) -> Unit = { throw InterruptedException("stopped") }

        assertThrows<InterruptedException> {
            HeldPress(events, failingSleep).holdThenRelease(pointer, HOLD_MS, stayingClient)
        }

        assertEquals(listOf(MouseEvent.MOUSE_RELEASED), postedIds())
    }

    private fun recordingSleep(slept: MutableList<Long>): (Long) -> Unit = { millis -> slept.add(millis) }

    private fun postedIds(): List<Int> = posted.filterIsInstance<MouseEvent>().map { event -> event.id }
}
