package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import java.awt.Window

internal const val SPLIT_WINDOWS_MESSAGE = "Both ends of a drag must be in one window"

internal data class PointerEnds(
    val from: TapTarget,
    val to: TapTarget,
)

internal sealed interface PointerPairPlan {
    data class Points(
        val window: Window,
        val from: PointerPlan.Aimed,
        val to: PointerPlan.Aimed,
    ) : PointerPairPlan

    data class Refused(
        val error: AgentError,
    ) : PointerPairPlan

    data object FocusBeingAnnounced : PointerPairPlan
}

internal fun pairOf(
    from: PointerPlan,
    to: PointerPlan,
): PointerPairPlan =
    when (from) {
        is PointerPlan.Aimed -> pairWith(from, to)
        is PointerPlan.Refused -> PointerPairPlan.Refused(from.error)
        PointerPlan.FocusBeingAnnounced -> PointerPairPlan.FocusBeingAnnounced
    }

private fun pairWith(
    from: PointerPlan.Aimed,
    to: PointerPlan,
): PointerPairPlan =
    when (to) {
        is PointerPlan.Aimed -> pairAimed(from, to)
        is PointerPlan.Refused -> PointerPairPlan.Refused(to.error)
        PointerPlan.FocusBeingAnnounced -> PointerPairPlan.FocusBeingAnnounced
    }

private fun pairAimed(
    from: PointerPlan.Aimed,
    to: PointerPlan.Aimed,
): PointerPairPlan {
    if (from.window != to.window) return PointerPairPlan.Refused(AgentError.BadRequest(SPLIT_WINDOWS_MESSAGE))
    return PointerPairPlan.Points(from.window, from, to)
}
