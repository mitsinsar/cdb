package dev.cdb.agent.input

import dev.cdb.protocol.request.DOUBLE_TAP_GAP_MS
import java.awt.event.InputEvent
import java.awt.event.MouseEvent

private const val FIRST_CLICK = 1
private const val SECOND_CLICK = 2

private val primaryButton =
    ClickButton(MouseEvent.BUTTON1, InputEvent.BUTTON1_DOWN_MASK, popupTriggerEventIds = emptySet())

internal val DOUBLE_TAP_GESTURE: PointerGesture =
    PointerGesture { target, events ->
        postClick(target, events, Click(primaryButton, FIRST_CLICK, NO_DELAY_MS))
        postClick(target, events, Click(primaryButton, SECOND_CLICK, DOUBLE_TAP_GAP_MS))
    }
