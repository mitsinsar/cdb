package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.DOUBLE_TAP_GAP_MS
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.AWTEvent
import java.awt.Component
import java.awt.EventQueue
import java.awt.event.MouseEvent
import java.awt.Point as AwtPoint

private const val FIXED_TIME_MILLIS = 1_000L
private const val FIRST_CLICK = 1
private const val SECOND_CLICK = 2
private const val EVENTS_PER_CLICK = 3

class DoubleTapGestureTest {
    @Test
    fun `counts the first click as one and the second as two when double-tapping`() {
        val events = postedMouseEvents()

        assertEquals(
            listOf(FIRST_CLICK, FIRST_CLICK, FIRST_CLICK, SECOND_CLICK, SECOND_CLICK, SECOND_CLICK),
            clickCounts(events),
        )
    }

    @Test
    fun `stamps the second click later by the double-tap gap when double-tapping`() {
        val events = postedMouseEvents()

        val secondClickTimes = events.drop(EVENTS_PER_CLICK).map { event -> event.`when` }
        assertEquals(List(EVENTS_PER_CLICK) { FIXED_TIME_MILLIS + DOUBLE_TAP_GAP_MS }, secondClickTimes)
        assertEquals(
            List(EVENTS_PER_CLICK) { FIXED_TIME_MILLIS },
            events.take(EVENTS_PER_CLICK).map { event ->
                event.`when`
            },
        )
    }

    private fun clickCounts(events: List<MouseEvent>): List<Int> = events.map { event -> event.clickCount }

    private fun postedMouseEvents(): List<MouseEvent> {
        val posted = mutableListOf<AWTEvent>()
        val queue =
            object : EventQueue() {
                override fun postEvent(event: AWTEvent) {
                    posted.add(event)
                }
            }
        val target = PointerTarget(object : Component() {}, AwtPoint(1, 1))

        DOUBLE_TAP_GESTURE.start(target, PointerEvents({ queue }, { FIXED_TIME_MILLIS }))

        return posted.filterIsInstance<MouseEvent>()
    }
}
