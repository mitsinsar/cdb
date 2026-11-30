package dev.cdb.agent.input

import java.awt.event.MouseEvent

private const val NO_CLICKS = 0
private const val NO_BUTTON = MouseEvent.NOBUTTON
private const val NO_MODIFIERS = 0

internal val HOVER_GESTURE: PointerGesture =
    PointerGesture { target, events ->
        events.post(target, hoverEvent(MouseEvent.MOUSE_ENTERED, target, events))
        events.post(target, hoverEvent(MouseEvent.MOUSE_MOVED, target, events))
    }

private fun hoverEvent(
    eventId: Int,
    target: PointerTarget,
    events: PointerEvents,
): MouseEventSpec =
    MouseEventSpec(
        id = eventId,
        button = NO_BUTTON,
        modifiers = NO_MODIFIERS,
        clickCount = NO_CLICKS,
        isPopupTrigger = false,
        location = target.location,
        whenMillis = events.nowMillis(),
    )
