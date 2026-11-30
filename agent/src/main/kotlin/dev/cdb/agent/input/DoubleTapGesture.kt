package dev.cdb.agent.input

import dev.cdb.protocol.request.DOUBLE_TAP_GAP_MS

private const val FIRST_CLICK = 1
private const val SECOND_CLICK = 2

internal val DOUBLE_TAP_GESTURE: PointerGesture =
    PointerGesture { target, events ->
        postClick(target, events, Click(PRIMARY_BUTTON, FIRST_CLICK, NO_DELAY_MS))
        postClick(target, events, Click(PRIMARY_BUTTON, SECOND_CLICK, DOUBLE_TAP_GAP_MS))
    }
