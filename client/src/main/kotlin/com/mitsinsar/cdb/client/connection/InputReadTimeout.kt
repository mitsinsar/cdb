package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DRAG_ENDS
import com.mitsinsar.cdb.protocol.request.LONGEST_STEP_SETTLE_MS
import com.mitsinsar.cdb.protocol.request.SCROLL_TO_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.STOPPED_SCROLL_RECHECK_MS
import com.mitsinsar.cdb.protocol.request.ScrollsIntoView

internal fun inputReadTimeout(stepCount: Int): Long = REQUEST_TIMEOUT_MS + inputStepsTimeout(stepCount)

internal fun inputStepsTimeout(stepCount: Int): Long = stepCount * (LONGEST_STEP_SETTLE_MS + INPUT_STEP_SENDING_MS)

internal fun scrollIntoViewAllowance(command: Command): Long {
    if (command !is ScrollsIntoView || !command.scrollIntoView) return 0L
    return scrolledTargetCount(command) * scrollIntoViewTimeout(SCROLL_TO_DEFAULT_MAX_STEPS)
}

private fun scrolledTargetCount(command: Command): Int = if (command is Command.Drag) DRAG_ENDS else 1

internal fun scrollIntoViewTimeout(maxSteps: Int): Long = inputStepsTimeout(maxSteps) + STOPPED_SCROLL_RECHECK_MS
