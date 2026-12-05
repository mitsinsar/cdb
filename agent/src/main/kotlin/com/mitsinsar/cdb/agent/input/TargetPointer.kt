package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EdtRun
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.Point
import com.mitsinsar.cdb.protocol.tree.UiNode
import java.awt.Window
import java.awt.Point as AwtPoint

internal data class PointerRequest(
    val target: TapTarget,
    val window: WindowSelector?,
    val gesture: PointerGesture,
    val targetWait: TargetWaitRequest,
    val scrollIntoView: Boolean,
    val pick: MatchPick = MatchPick.ByIndex,
)

internal data class PointerPairRequest(
    val ends: PointerEnds,
    val window: WindowSelector?,
    val gesture: PointerGesture,
    val via: List<Point>,
    val targetWait: TargetWaitRequest,
    val scrollIntoView: Boolean,
)

internal sealed interface TargetPoint {
    data class Pointed(
        val window: Window,
        val node: UiNode?,
        val pointer: PointerTarget,
        val scrolledSteps: Int = 0,
    ) : TargetPoint

    // A miss can be waited out while its final answer differs: a screen menu bar item with the target's name is
    // refused only once the wait is over, since the element itself may still appear until then.
    data class Refused(
        val error: AgentError,
        val errorAfterWait: AgentError = error,
    ) : TargetPoint

    data object Abandoned : TargetPoint

    data object FocusBeingAnnounced : TargetPoint
}

internal sealed interface TargetPair {
    data class Pointed(
        val from: UiNode?,
        val to: UiNode?,
        val pressed: PointerTarget,
        val endLocation: AwtPoint,
        val viaLocations: List<AwtPoint>,
        val scrolledSteps: Int = 0,
    ) : TargetPair

    data class Refused(
        val error: AgentError,
    ) : TargetPair

    data object Abandoned : TargetPair

    data object FocusBeingAnnounced : TargetPair
}

internal class TargetPointer(
    private val planner: PointerPlanner,
    private val events: PointerEvents,
) {
    fun point(
        request: PointerRequest,
        run: EdtRun,
    ): TargetPoint = pointPlanned(planFor(request, run), request.gesture, run)

    fun pointOrScroll(
        request: PointerRequest,
        run: EdtRun,
    ): Pointing {
        val plan = planFor(request, run)
        if (plan is PointerPlan.ScrolledOut) return Pointing.NeedsScroll
        return Pointing.Final(pointPlanned(plan, request.gesture, run))
    }

    fun pointAtWindowCentre(
        window: WindowSelector?,
        gesture: PointerGesture,
        run: EdtRun,
    ): TargetPoint = pointPlanned(planner.planWindowCentre(window, run.deadlineNanos), gesture, run)

    fun pointPair(
        request: PointerPairRequest,
        run: EdtRun,
    ): TargetPair = pointPairPlanned(planner.planPair(request.ends, request.window, run.deadlineNanos), request, run)

    fun pointPairOrScroll(
        request: PointerPairRequest,
        run: EdtRun,
    ): PairPointing {
        val plan = planner.planPair(request.ends, request.window, run.deadlineNanos)
        if (plan is PointerPairPlan.ScrolledOut) return PairPointing.NeedsScroll(plan.end)
        return PairPointing.Final(pointPairPlanned(plan, request, run))
    }

    private fun planFor(
        request: PointerRequest,
        run: EdtRun,
    ): PointerPlan = planner.plan(PickedTarget(request.target, request.pick), request.window, run.deadlineNanos)

    private fun pointPairPlanned(
        plan: PointerPairPlan,
        request: PointerPairRequest,
        run: EdtRun,
    ): TargetPair =
        when (plan) {
            is PointerPairPlan.Refused -> TargetPair.Refused(plan.error)
            is PointerPairPlan.Points -> pointBoth(plan, request, run)
            is PointerPairPlan.ScrolledOut -> TargetPair.Refused(plan.miss)
            PointerPairPlan.FocusBeingAnnounced -> TargetPair.FocusBeingAnnounced
        }

    private fun pointPlanned(
        plan: PointerPlan,
        gesture: PointerGesture,
        run: EdtRun,
    ): TargetPoint =
        when (plan) {
            is PointerPlan.Refused -> TargetPoint.Refused(plan.error, plan.errorAfterWait)
            is PointerPlan.Aimed -> pointAimed(plan, gesture, run)
            is PointerPlan.ScrolledOut -> TargetPoint.Refused(plan.miss.error, plan.miss.errorAfterWait)
            PointerPlan.FocusBeingAnnounced -> TargetPoint.FocusBeingAnnounced
        }

    private fun pointAimed(
        plan: PointerPlan.Aimed,
        gesture: PointerGesture,
        run: EdtRun,
    ): TargetPoint {
        val pointer =
            events.resolve(plan.window, plan.point)
                ?: return TargetPoint.Refused(AgentError.BadRequest(plan.outsideWindowMessage))
        if (!run.tryCommit()) return TargetPoint.Abandoned
        gesture.start(pointer, events)
        return TargetPoint.Pointed(plan.window, plan.node, pointer)
    }

    private fun pointBoth(
        plan: PointerPairPlan.Points,
        request: PointerPairRequest,
        run: EdtRun,
    ): TargetPair {
        val pressed =
            events.resolve(plan.window, plan.from.point)
                ?: return TargetPair.Refused(AgentError.BadRequest(plan.from.outsideWindowMessage))
        val endLocation =
            events.locateFor(pressed, plan.window, plan.to.point)
                ?: return TargetPair.Refused(AgentError.BadRequest(plan.to.outsideWindowMessage))
        val viaLocations =
            when (val via = events.locateVia(pressed, plan.window, request.via)) {
                is ViaLocations.Located -> via.points
                is ViaLocations.Outside -> return TargetPair.Refused(AgentError.BadRequest(via.message))
            }
        if (!run.tryCommit()) return TargetPair.Abandoned
        request.gesture.start(pressed, events)
        return TargetPair.Pointed(plan.from.node, plan.to.node, pressed, endLocation, viaLocations)
    }
}
