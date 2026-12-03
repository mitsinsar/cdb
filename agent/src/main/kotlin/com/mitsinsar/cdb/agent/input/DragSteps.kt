package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import java.awt.event.MouseEvent
import java.awt.Point as AwtPoint

internal data class DragMotion(
    val pointsAfterStart: List<AwtPoint>,
    val steps: Int,
    val durationMs: Long,
)

internal sealed interface DragResult {
    data object Dropped : DragResult

    data object ClientLeft : DragResult
}

internal class DragSteps(
    private val events: PointerEvents,
    private val sleepMillis: (Long) -> Unit,
) {
    fun dragThenRelease(
        pointer: PointerTarget,
        motion: DragMotion,
        client: ClientLink,
    ): DragResult {
        val stroke = Stroke(pointer)
        return try {
            drag(stroke, motion, client)
        } finally {
            events.post(stroke.reached, primaryButtonEvent(MouseEvent.MOUSE_RELEASED, stroke.reached, events))
        }
    }

    private fun drag(
        stroke: Stroke,
        motion: DragMotion,
        client: ClientLink,
    ): DragResult {
        val path = pathThrough(listOf(stroke.pointer.location) + motion.pointsAfterStart, motion.steps)
        val stepDelayMs = motion.durationMs / path.size
        for (point in path) {
            val sleep = sleepWhileConnected(stepDelayMs, client, sleepMillis)
            if (sleep == ConnectedSleep.ClientLeft) return DragResult.ClientLeft
            stroke.reached = stroke.pointer.copy(location = point)
            events.post(stroke.reached, draggedEvent(stroke.reached))
        }
        return DragResult.Dropped
    }

    private fun draggedEvent(target: PointerTarget): MouseEventSpec =
        MouseEventSpec(
            id = MouseEvent.MOUSE_DRAGGED,
            button = MouseEvent.NOBUTTON,
            modifiers = PRIMARY_BUTTON.downMask,
            clickCount = NO_CLICKS,
            isPopupTrigger = false,
            location = target.location,
            whenMillis = events.nowMillis(),
        )

    private class Stroke(
        val pointer: PointerTarget,
    ) {
        var reached: PointerTarget = pointer
    }
}
