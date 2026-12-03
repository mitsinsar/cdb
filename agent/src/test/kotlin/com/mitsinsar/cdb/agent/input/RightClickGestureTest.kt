package com.mitsinsar.cdb.agent.input

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.AWTEvent
import java.awt.Component
import java.awt.EventQueue
import java.awt.event.InputEvent
import java.awt.event.MouseEvent
import java.awt.Point as AwtPoint

private const val FIXED_TIME_MILLIS = 1_000L

class RightClickGestureTest {
    @Test
    fun `marks the release as the popup trigger when the platform triggers on release`() {
        val events = postedMouseEvents(PopupTrigger.ON_RELEASE)

        assertEquals(listOf(MouseEvent.MOUSE_RELEASED), popupTriggerIds(events))
    }

    @Test
    fun `marks the press as the popup trigger when the platform triggers on press`() {
        val events = postedMouseEvents(PopupTrigger.ON_PRESS)

        assertEquals(listOf(MouseEvent.MOUSE_PRESSED), popupTriggerIds(events))
    }

    @Test
    fun `holds the right button down only during the press`() {
        val events = postedMouseEvents(PopupTrigger.ON_PRESS)

        val downMasks = events.map { event -> event.modifiersEx and InputEvent.BUTTON3_DOWN_MASK }
        assertEquals(listOf(InputEvent.BUTTON3_DOWN_MASK, 0, 0), downMasks)
    }

    private fun popupTriggerIds(events: List<MouseEvent>): List<Int> =
        events.filter { event -> event.isPopupTrigger }.map { event -> event.id }

    private fun postedMouseEvents(trigger: PopupTrigger): List<MouseEvent> {
        val posted = mutableListOf<AWTEvent>()
        val queue =
            object : EventQueue() {
                override fun postEvent(event: AWTEvent) {
                    posted.add(event)
                }
            }
        val target = PointerTarget(object : Component() {}, AwtPoint(1, 1))

        rightClickGesture(trigger).start(target, PointerEvents({ queue }, { FIXED_TIME_MILLIS }))

        return posted.filterIsInstance<MouseEvent>()
    }
}
