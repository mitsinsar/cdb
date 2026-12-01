package dev.cdb.agent.input

import dev.cdb.agent.tree.indexOf
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.SCROLL_UNTIL_MAX_STEPS
import dev.cdb.protocol.request.SCROLL_UNTIL_MIN_STEPS
import dev.cdb.protocol.request.TapTarget

internal sealed interface ScrollUntilCheck {
    data object Accepted : ScrollUntilCheck

    data class Refused(
        val message: String,
    ) : ScrollUntilCheck
}

internal fun checkScrollUntil(scrollUntil: Command.ScrollUntil): ScrollUntilCheck =
    when {
        scrollUntil.maxSteps !in SCROLL_UNTIL_MIN_STEPS..SCROLL_UNTIL_MAX_STEPS -> {
            ScrollUntilCheck.Refused(maxStepsOutOfRangeMessage(scrollUntil.maxSteps))
        }

        scrollUntil.timeoutMs <= 0 -> {
            ScrollUntilCheck.Refused(timeoutNotPositiveMessage(scrollUntil.timeoutMs))
        }

        scrollUntil.target is TapTarget.At || scrollUntil.container is TapTarget.At -> {
            ScrollUntilCheck.Refused(POINT_REFUSED_MESSAGE)
        }

        isIndexed(scrollUntil.target) -> {
            ScrollUntilCheck.Refused(INDEX_REFUSED_MESSAGE)
        }

        else -> {
            ScrollUntilCheck.Accepted
        }
    }

private fun isIndexed(target: TapTarget): Boolean = target !is TapTarget.ByMark && indexOf(target) != null
