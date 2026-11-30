package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtRun
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.tree.UiNode
import java.awt.Window

internal data class PointerRequest(
    val target: TapTarget,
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
}
