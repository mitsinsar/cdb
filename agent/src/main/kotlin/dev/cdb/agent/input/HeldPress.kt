package dev.cdb.agent.input

import dev.cdb.agent.server.ClientLink
import java.awt.event.MouseEvent

internal const val HOLD_SLICE_MS = 50L
private const val SINGLE_PRESS = 1
private const val NO_MODIFIERS = 0

internal sealed interface HoldResult {
    data object Released : HoldResult

    data object ClientLeft : HoldResult
}

internal val PRESS_GESTURE: PointerGesture =
    PointerGesture { target, events ->
        events.post(target, primaryButtonEvent(MouseEvent.MOUSE_PRESSED, target, events))
    }

internal class HeldPress(
    private val events: PointerEvents,
    private val sleepMillis: (Long) -> Unit,
) {
    fun holdThenRelease(
        pointer: PointerTarget,
        holdMs: Long,
        client: ClientLink,
    ): HoldResult =
        try {
            hold(holdMs, client)
        } finally {
            events.post(pointer, primaryButtonEvent(MouseEvent.MOUSE_RELEASED, pointer, events))
        }

    private fun hold(
        holdMs: Long,
        client: ClientLink,
    ): HoldResult {
        var remainingMs = holdMs
        while (remainingMs > 0) {
            if (client.hasDisconnected()) return HoldResult.ClientLeft
            val sliceMs = minOf(remainingMs, HOLD_SLICE_MS)
            sleepMillis(sliceMs)
            remainingMs -= sliceMs
        }
        return HoldResult.Released
    }
}

private fun primaryButtonEvent(
    eventId: Int,
    target: PointerTarget,
    events: PointerEvents,
): MouseEventSpec =
    MouseEventSpec(
        id = eventId,
        button = PRIMARY_BUTTON.button,
        modifiers = modifiersFor(eventId),
        clickCount = SINGLE_PRESS,
        isPopupTrigger = false,
        location = target.location,
        whenMillis = events.nowMillis(),
    )

private fun modifiersFor(eventId: Int): Int {
    val isPress = eventId == MouseEvent.MOUSE_PRESSED
    return if (isPress) PRIMARY_BUTTON.downMask else NO_MODIFIERS
}
