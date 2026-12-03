package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WaitCondition
import java.util.concurrent.TimeUnit

internal const val BUSY_MESSAGE = "Something keeps recomposing or animating"

internal fun timeoutMessageOf(request: WaitRequest): String {
    val seconds = TimeUnit.NANOSECONDS.toMillis(request.timeoutNanos) / MILLIS_PER_SECOND.toDouble()
    return "Timed out after ${seconds}s waiting for ${describe(request.condition)}"
}

internal const val NO_COMPOSE_MESSAGE = "No Compose window has appeared yet"

internal fun busyOf(
    condition: WaitCondition,
    lastBusy: String?,
): String? {
    if (condition != WaitCondition.Idle) return null
    return lastBusy ?: NO_COMPOSE_MESSAGE
}

private const val MILLIS_PER_SECOND = 1_000

private fun describe(condition: WaitCondition): String =
    when (condition) {
        is WaitCondition.Appears -> "${describe(condition.target)} to appear"
        is WaitCondition.Gone -> "${describe(condition.target)} to go"
        is WaitCondition.Changes -> "${describe(condition.target)} to change"
        is WaitCondition.Holds -> "${describe(condition.target)} to hold"
        WaitCondition.Idle -> "the app to go idle"
    }

private fun describe(target: TapTarget): String =
    when (target) {
        is TapTarget.ByText -> "\"${target.text}\""
        is TapTarget.ByTag -> "tag \"${target.tag}\""
        is TapTarget.ByRole -> "role \"${target.role}\""
        is TapTarget.At -> "${target.x},${target.y}"
        is TapTarget.ByMark -> "element ${target.number}"
    }
