package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.ScrollDirection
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
    private val rotationPerStep: Int,
) {
    fun scroll(
        pointer: PointerTarget,
        wheel: WheelScroll,
        client: ClientLink,
    ): WheelResult {
        repeat(wheel.steps) { stepsDone ->
            if (client.hasDisconnected()) return WheelResult.ClientLeft(stepsDone)
            step(pointer, wheel)
        }
        return WheelResult.Scrolled(wheel.steps)
    }

    private fun step(
        pointer: PointerTarget,
        wheel: WheelScroll,
    ) {
        val notch = wheelOf(wheel.direction, pointer.location, events.nowMillis())
        val mark = recompositionWait.mark()
        events.postWheel(pointer, notch.copy(rotation = notch.rotation * rotationPerStep * wheel.stepShare))
        recompositionWait.awaitRecompositionSince(mark)
    }
}
