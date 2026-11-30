package dev.cdb.agent.input

import java.awt.event.InputEvent
import java.awt.event.MouseEvent

internal val TAP_GESTURE: PointerGesture =
    singleClickGesture(ClickButton(MouseEvent.BUTTON1, InputEvent.BUTTON1_DOWN_MASK, popupTriggerEventIds = emptySet()))
