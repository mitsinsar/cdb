package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtRun
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.tree.UiNode
import java.awt.Window
import java.awt.Point as AwtPoint

internal data class PointerRequest(
    val target: TapTarget,
    val window: WindowSelector?,
    val gesture: PointerGesture,
)

internal data class PointerPairRequest(
    val ends: PointerEnds,
    val window: WindowSelector?,
    val gesture: PointerGesture,
)

internal sealed interface TargetPoint {
    data class Pointed(
        val window: Window,
        val node: UiNode?,
        val pointer: PointerTarget,
    ) : TargetPoint

    data class Refused(
        val error: AgentError,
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
    ): TargetPoint = pointPlanned(planner.plan(request.target, request.window, run.deadlineNanos), request.gesture, run)

    fun pointAtWindowCentre(
        window: WindowSelector?,
        gesture: PointerGesture,
        run: EdtRun,
    ): TargetPoint = pointPlanned(planner.planWindowCentre(window, run.deadlineNanos), gesture, run)

    fun pointPair(
        request: PointerPairRequest,
        run: EdtRun,
    ): TargetPair =
        when (val plan = planner.planPair(request.ends, request.window, run.deadlineNanos)) {
            is PointerPairPlan.Refused -> TargetPair.Refused(plan.error)
            is PointerPairPlan.Points -> pointBoth(plan, request.gesture, run)
            PointerPairPlan.FocusBeingAnnounced -> TargetPair.FocusBeingAnnounced
        }

    private fun pointPlanned(
        plan: PointerPlan,
        gesture: PointerGesture,
        run: EdtRun,
    ): TargetPoint =
        when (plan) {
            is PointerPlan.Refused -> TargetPoint.Refused(plan.error)
            is PointerPlan.Aimed -> pointAimed(plan, gesture, run)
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
        gesture: PointerGesture,
        run: EdtRun,
    ): TargetPair {
        val pressed =
            events.resolve(plan.window, plan.from.point)
                ?: return TargetPair.Refused(AgentError.BadRequest(plan.from.outsideWindowMessage))
        val endLocation =
            events.locateFor(pressed, plan.window, plan.to.point)
                ?: return TargetPair.Refused(AgentError.BadRequest(plan.to.outsideWindowMessage))
        if (!run.tryCommit()) return TargetPair.Abandoned
        gesture.start(pressed, events)
        return TargetPair.Pointed(plan.from.node, plan.to.node, pressed, endLocation)
    }
}
