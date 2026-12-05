package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_MIN_STEPS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch

internal const val POINT_REFUSED_MESSAGE = "Scrolling until an element shows needs elements, not window coordinates"

internal const val INDEX_REFUSED_MESSAGE =
    "Scrolling until an element shows stops at the first match that shows, so it takes no index"

internal fun maxStepsOutOfRangeMessage(maxSteps: Int): String =
    "Scrolling up to $maxSteps steps is outside $SCROLL_UNTIL_MIN_STEPS..$SCROLL_UNTIL_MAX_STEPS steps"

internal fun timeoutNotPositiveMessage(timeoutMs: Long): String =
    "A timeout of $timeoutMs ms is too short; give one above 0 ms"

internal fun notFoundAfterStepsMessage(
    steps: Int,
    target: TapTarget,
): String = "Scrolled ${countSteps(steps)} without finding ${describe(target)}"

internal fun scrollUntilClientLeftMessage(steps: Int): String =
    "The client disconnected after ${countSteps(steps)} of scrolling until an element shows"

internal fun countSteps(steps: Int): String {
    if (steps == 1) return "1 step"
    return "$steps steps"
}

private fun describe(target: TapTarget): String =
    when (target) {
        is TapTarget.ByText -> describeText(target)
        is TapTarget.ByTag -> "an element tagged \"${target.tag}\""
        is TapTarget.ByRole -> "an element with role \"${target.role}\""
        is TapTarget.At -> "${target.x},${target.y}"
        is TapTarget.ByMark -> "element ${target.number}"
    }

private fun describeText(target: TapTarget.ByText): String =
    when (target.match) {
        TextMatch.EXACT -> "\"${target.text}\""
        TextMatch.CONTAINS -> "an element containing \"${target.text}\""
        TextMatch.REGEX -> "an element matching \"${target.text}\""
    }
