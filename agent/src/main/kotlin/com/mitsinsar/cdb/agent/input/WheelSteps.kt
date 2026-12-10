package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.tree.Bounds
import java.awt.Point
import java.awt.event.InputEvent

private const val TOWARD_START_ROTATION = -1.0
private const val TOWARD_END_ROTATION = 1.0
internal const val WHOLE_STEP = 1.0

internal data class WheelScroll(
    val direction: ScrollDirection,
    val steps: Int,
    val stepShare: Double = WHOLE_STEP,
)

internal data class ScrolledPane(
    val pointer: PointerTarget,
    val bounds: Bounds,
)

// Without a container the pointer sits at the window's centre, and the window is the best guess at the pane there.
internal fun scrolledPaneOf(point: TargetPoint.Pointed): ScrolledPane {
    val bounds = point.node?.bounds ?: Bounds(0.0, 0.0, point.window.width.toDouble(), point.window.height.toDouble())
    return ScrolledPane(point.pointer, bounds)
}

internal sealed interface WheelResult {
    data class Scrolled(
        val steps: Int,
    ) : WheelResult

    data class ClientLeft(
        val steps: Int,
    ) : WheelResult
}

// Compose Desktop reads a wheel event with the shift mask as a horizontal scroll.
internal fun wheelOf(
    direction: ScrollDirection,
    location: Point,
    whenMillis: Long,
): WheelEventSpec = WheelEventSpec(rotationOf(direction), modifiersOf(direction), location, whenMillis)

private fun rotationOf(direction: ScrollDirection): Double =
    when (direction) {
        ScrollDirection.UP, ScrollDirection.LEFT -> TOWARD_START_ROTATION
        ScrollDirection.DOWN, ScrollDirection.RIGHT -> TOWARD_END_ROTATION
    }

private fun modifiersOf(direction: ScrollDirection): Int =
    when (direction) {
        ScrollDirection.UP, ScrollDirection.DOWN -> NO_MODIFIERS
        ScrollDirection.LEFT, ScrollDirection.RIGHT -> InputEvent.SHIFT_DOWN_MASK
    }

internal class WheelSteps(
    private val events: PointerEvents,
    private val recompositionWait: RecompositionWait,
    private val stepRotation: StepRotation,
) {
    fun scroll(
        pane: ScrolledPane,
        wheel: WheelScroll,
        client: ClientLink,
    ): WheelResult {
        repeat(wheel.steps) { stepsDone ->
            if (client.hasDisconnected()) return WheelResult.ClientLeft(stepsDone)
            step(pane, wheel)
        }
        return WheelResult.Scrolled(wheel.steps)
    }

    private fun step(
        pane: ScrolledPane,
        wheel: WheelScroll,
    ) {
        val notch = wheelOf(wheel.direction, pane.pointer.location, events.nowMillis())
        val notches = stepRotation.notchesFor(extentAlong(pane.bounds, wheel.direction))
        val mark = recompositionWait.mark()
        events.postWheel(pane.pointer, notch.copy(rotation = notch.rotation * notches * wheel.stepShare))
        recompositionWait.awaitRecompositionSince(mark)
    }
}

private fun extentAlong(
    bounds: Bounds,
    direction: ScrollDirection,
): Double =
    when (direction) {
        ScrollDirection.UP, ScrollDirection.DOWN -> bounds.height
        ScrollDirection.LEFT, ScrollDirection.RIGHT -> bounds.width
    }
