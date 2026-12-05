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

    data class ScrolledOut(
        val end: TapTarget,
        val miss: AgentError,
    ) : PointerPairPlan

    data object FocusBeingAnnounced : PointerPairPlan
}

internal data class PlannedEnds(
    val from: PointerPlan,
    val to: PointerPlan,
)

internal fun pairOf(
    ends: PointerEnds,
    planned: PlannedEnds,
): PointerPairPlan =
    when (val from = planned.from) {
        is PointerPlan.Aimed -> pairWith(from, ends.to, planned.to)
        is PointerPlan.Refused -> PointerPairPlan.Refused(from.error)
        is PointerPlan.ScrolledOut -> scrolledOutEnd(ends.from, from)
        PointerPlan.FocusBeingAnnounced -> PointerPairPlan.FocusBeingAnnounced
    }

private fun pairWith(
    from: PointerPlan.Aimed,
    toEnd: TapTarget,
    to: PointerPlan,
): PointerPairPlan =
    when (to) {
        is PointerPlan.Aimed -> pairAimed(from, to)
        is PointerPlan.Refused -> PointerPairPlan.Refused(to.error)
        is PointerPlan.ScrolledOut -> scrolledOutEnd(toEnd, to)
        PointerPlan.FocusBeingAnnounced -> PointerPairPlan.FocusBeingAnnounced
    }

private fun scrolledOutEnd(
    end: TapTarget,
    plan: PointerPlan.ScrolledOut,
): PointerPairPlan = PointerPairPlan.ScrolledOut(end, plan.miss.error)

private fun pairAimed(
    from: PointerPlan.Aimed,
    to: PointerPlan.Aimed,
): PointerPairPlan {
    if (from.window != to.window) return PointerPairPlan.Refused(AgentError.BadRequest(SPLIT_WINDOWS_MESSAGE))
    return PointerPairPlan.Points(from.window, from, to)
}
