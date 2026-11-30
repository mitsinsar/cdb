package dev.cdb.agent.input

import java.awt.event.InputEvent
import java.awt.event.MouseEvent

private const val SINGLE_CLICK = 1
private const val NO_MODIFIERS = 0
internal const val NO_DELAY_MS = 0L

internal data class Click(
    val button: ClickButton,
    val clickCount: Int,
    val delayMillis: Long,
)

internal data class ClickButton(
    val button: Int,
    val downMask: Int,
    val popupTriggerEventIds: Set<Int>,
)

internal val PRIMARY_BUTTON =
    ClickButton(MouseEvent.BUTTON1, InputEvent.BUTTON1_DOWN_MASK, popupTriggerEventIds = emptySet())

internal fun singleClickGesture(button: ClickButton): PointerGesture =
    PointerGesture { target, events -> postClick(target, events, Click(button, SINGLE_CLICK, NO_DELAY_MS)) }

internal fun postClick(
    target: PointerTarget,
    events: PointerEvents,
    click: Click,
) = ClickPoster(target, events, click).click()

private class ClickPoster(
    private val target: PointerTarget,
    private val events: PointerEvents,
    private val click: Click,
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
                button = click.button.button,
                modifiers = modifiersFor(eventId),
                clickCount = click.clickCount,
                isPopupTrigger = eventId in click.button.popupTriggerEventIds,
                location = target.location,
                whenMillis = events.nowMillis() + click.delayMillis,
            )
        events.post(target, spec)
    }

    private fun modifiersFor(eventId: Int): Int {
        val isPress = eventId == MouseEvent.MOUSE_PRESSED
        return if (isPress) click.button.downMask else NO_MODIFIERS
    }
}
