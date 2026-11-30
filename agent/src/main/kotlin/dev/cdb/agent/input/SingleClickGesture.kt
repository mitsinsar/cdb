package dev.cdb.agent.input

import java.awt.event.MouseEvent

private const val SINGLE_CLICK = 1
private const val NO_MODIFIERS = 0

internal data class ClickButton(
    val button: Int,
    val downMask: Int,
    val popupTriggerEventIds: Set<Int>,
)

internal fun singleClickGesture(button: ClickButton): PointerGesture =
    PointerGesture { target, events -> ClickPoster(target, events, button).click() }

private class ClickPoster(
    private val target: PointerTarget,
    private val events: PointerEvents,
    private val button: ClickButton,
) {
    fun click() {
        try {
            post(MouseEvent.MOUSE_PRESSED)
        } finally {
            post(MouseEvent.MOUSE_RELEASED)
        }
        post(MouseEvent.MOUSE_CLICKED)
    }

    private fun post(eventId: Int) {
        val spec =
            MouseEventSpec(
                id = eventId,
                button = button.button,
                modifiers = modifiersFor(eventId),
                clickCount = SINGLE_CLICK,
                isPopupTrigger = eventId in button.popupTriggerEventIds,
                location = target.location,
                whenMillis = events.nowMillis(),
            )
        events.post(target, spec)
    }

    private fun modifiersFor(eventId: Int): Int {
        val isPress = eventId == MouseEvent.MOUSE_PRESSED
        return if (isPress) button.downMask else NO_MODIFIERS
    }
}
