package com.mitsinsar.cdb.agent.input

import java.awt.event.InputEvent
import java.awt.event.MouseEvent

internal fun rightClickGesture(trigger: PopupTrigger): PointerGesture =
    singleClickGesture(
        ClickButton(MouseEvent.BUTTON3, InputEvent.BUTTON3_DOWN_MASK, setOf(popupTriggerEventId(trigger))),
    )

private fun popupTriggerEventId(trigger: PopupTrigger): Int =
    when (trigger) {
        PopupTrigger.ON_PRESS -> MouseEvent.MOUSE_PRESSED
        PopupTrigger.ON_RELEASE -> MouseEvent.MOUSE_RELEASED
    }
