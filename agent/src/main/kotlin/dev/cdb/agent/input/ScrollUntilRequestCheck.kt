package dev.cdb.agent.input

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.SCROLL_UNTIL_MAX_STEPS
import dev.cdb.protocol.request.TapTarget

internal const val SCROLL_UNTIL_MIN_STEPS = 1

internal fun refusalOf(scrollUntil: Command.ScrollUntil): String? =
    when {
        scrollUntil.maxSteps !in SCROLL_UNTIL_MIN_STEPS..SCROLL_UNTIL_MAX_STEPS -> {
            maxStepsOutOfRangeMessage(scrollUntil.maxSteps)
        }

        scrollUntil.timeoutMs <= 0 -> {
            timeoutNotPositiveMessage(scrollUntil.timeoutMs)
        }

        scrollUntil.target is TapTarget.At || scrollUntil.container is TapTarget.At -> {
            POINT_REFUSED_MESSAGE
        }

        hasIndex(scrollUntil.target) -> {
            INDEX_REFUSED_MESSAGE
        }

        else -> {
            null
        }
    }

private fun hasIndex(target: TapTarget): Boolean =
    when (target) {
        is TapTarget.ByText -> target.index != null
        is TapTarget.ByTag -> target.index != null
        is TapTarget.At -> false
    }
