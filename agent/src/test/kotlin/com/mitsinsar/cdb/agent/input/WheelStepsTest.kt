package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.AWTEvent
import java.awt.Component
import java.awt.EventQueue
import java.awt.event.InputEvent
import java.awt.event.MouseWheelEvent
import java.awt.Point as AwtPoint

private const val FIXED_TIME_MILLIS = 1_000L
private const val STEPS = 3
private const val STEPS_BEFORE_DISCONNECT = 2
private const val ROTATION_PER_STEP = 5
private const val PANE_WIDTH = 300.0
private const val PANE_HEIGHT = 700.0
private const val POINTS_PER_NOTCH = 100.0

class WheelStepsTest {
    private val posted = mutableListOf<AWTEvent>()
    private val queue =
        object : EventQueue() {
            override fun postEvent(event: AWTEvent) {
                posted.add(event)
            }
        }
    private val events = PointerEvents({ queue }, { FIXED_TIME_MILLIS })
    private val component = object : Component() {}
    private val pointer = PointerTarget(component, AwtPoint(4, 5))
    private val unreadableRecomposer = RecompositionWait({ RecomposerRead.Unavailable }, { 0L }, { })
    private val pane = ScrolledPane(pointer, Bounds(0.0, 0.0, PANE_WIDTH, PANE_HEIGHT))
    private val wheelSteps = WheelSteps(events, unreadableRecomposer, { ROTATION_PER_STEP.toDouble() })

    @Test
    fun `turns each direction into its wheel rotation and mask`() {
        val location = AwtPoint(1, 2)

        val wheels =
            ScrollDirection.entries.associateWith { direction ->
                wheelOf(
                    direction,
                    location,
                    FIXED_TIME_MILLIS,
                )
            }

        val expected =
            mapOf(
                ScrollDirection.DOWN to WheelEventSpec(1.0, NO_MODIFIERS, location, FIXED_TIME_MILLIS),
                ScrollDirection.UP to WheelEventSpec(-1.0, NO_MODIFIERS, location, FIXED_TIME_MILLIS),
                ScrollDirection.RIGHT to WheelEventSpec(1.0, InputEvent.SHIFT_DOWN_MASK, location, FIXED_TIME_MILLIS),
                ScrollDirection.LEFT to WheelEventSpec(-1.0, InputEvent.SHIFT_DOWN_MASK, location, FIXED_TIME_MILLIS),
            )
        assertEquals(expected, wheels)
    }

    @Test
    fun `posts one wheel event turning the rotation per step at the pointer for each step`() {
        val result = wheelSteps.scroll(pane, WheelScroll(ScrollDirection.RIGHT, STEPS), ClientLink { false })

        val wheels = posted.filterIsInstance<MouseWheelEvent>().map(::describe)
        val expected = WheelDescription(component, pointer.location, ROTATION_PER_STEP, InputEvent.SHIFT_DOWN_MASK)
        assertEquals(WheelResult.Scrolled(STEPS), result)
        assertEquals(List(STEPS) { expected }, wheels)
    }

    @Test
    fun `stops scrolling when the client disconnects`() {
        val leavingClient = ClientLink { posted.size >= STEPS_BEFORE_DISCONNECT }

        val result = wheelSteps.scroll(pane, WheelScroll(ScrollDirection.DOWN, STEPS), leavingClient)

        assertEquals(WheelResult.ClientLeft(STEPS_BEFORE_DISCONNECT), result)
        assertEquals(STEPS_BEFORE_DISCONNECT, posted.size)
    }

    @Test
    fun `sizes the notches from the pane's extent along the scroll direction`() {
        val paneSized = WheelSteps(events, unreadableRecomposer, { extent -> extent / POINTS_PER_NOTCH })

        paneSized.scroll(pane, WheelScroll(ScrollDirection.RIGHT, 1), ClientLink { false })
        paneSized.scroll(pane, WheelScroll(ScrollDirection.DOWN, 1), ClientLink { false })

        val rotations = posted.filterIsInstance<MouseWheelEvent>().map(MouseWheelEvent::getPreciseWheelRotation)
        assertEquals(listOf(PANE_WIDTH / POINTS_PER_NOTCH, PANE_HEIGHT / POINTS_PER_NOTCH), rotations)
    }

    private data class WheelDescription(
        val component: Component,
        val location: AwtPoint,
        val rotation: Int,
        val modifiers: Int,
        val scrollType: Int = MouseWheelEvent.WHEEL_UNIT_SCROLL,
        val scrollAmount: Int = 1,
    )

    private fun describe(event: MouseWheelEvent): WheelDescription =
        WheelDescription(
            event.component,
            event.point,
            event.wheelRotation,
            event.modifiersEx,
            event.scrollType,
            event.scrollAmount,
        )
}
