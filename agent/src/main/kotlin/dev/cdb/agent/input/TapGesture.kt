package dev.cdb.agent.input

import java.awt.event.InputEvent
import java.awt.event.MouseEvent

private const val SINGLE_CLICK = 1
private const val NO_MODIFIERS = 0
private const val IS_POPUP_TRIGGER = false

private data class PrimaryButtonEvent(
    val id: Int,
    val modifiers: Int,
)

private val press = PrimaryButtonEvent(MouseEvent.MOUSE_PRESSED, InputEvent.BUTTON1_DOWN_MASK)
private val release = PrimaryButtonEvent(MouseEvent.MOUSE_RELEASED, NO_MODIFIERS)
private val click = PrimaryButtonEvent(MouseEvent.MOUSE_CLICKED, NO_MODIFIERS)

internal val TAP_GESTURE: PointerGesture =
    PointerGesture { target, events ->
        try {
            postPrimaryButton(target, events, press)
        } finally {
            postPrimaryButton(target, events, release)
        }
        postPrimaryButton(target, events, click)
    }

private fun postPrimaryButton(
    target: PointerTarget,
    events: PointerEvents,
    event: PrimaryButtonEvent,
) {
    val spec =
        MouseEventSpec(
            id = event.id,
            button = MouseEvent.BUTTON1,
            modifiers = event.modifiers,
            clickCount = SINGLE_CLICK,
            isPopupTrigger = IS_POPUP_TRIGGER,
            location = target.location,
            whenMillis = events.nowMillis(),
        )
    events.post(target, spec)
}
