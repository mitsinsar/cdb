package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtRun
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.tree.UiNode
import java.awt.Window

internal sealed interface TargetClick {
    data class Clicked(
        val window: Window,
        val node: UiNode?,
    ) : TargetClick

    data class Refused(
        val error: AgentError,
    ) : TargetClick

    data object Abandoned : TargetClick

    data object FocusBeingAnnounced : TargetClick
}

internal class TargetClicker(
    private val tapPlanner: TapPlanner,
    private val clickSender: ClickSender,
) {
    fun click(
        tap: Command.Tap,
        run: EdtRun,
    ): TargetClick =
        when (val plan = tapPlanner.planTap(tap, run.deadlineNanos)) {
            is TapPlan.Refused -> TargetClick.Refused(plan.error)
            is TapPlan.Click -> clickPlanned(plan, run)
            TapPlan.FocusBeingAnnounced -> TargetClick.FocusBeingAnnounced
        }

    private fun clickPlanned(
        plan: TapPlan.Click,
        run: EdtRun,
    ): TargetClick {
        if (run.isAbandoned) return TargetClick.Abandoned
        return when (clickSender.click(plan.window, plan.point)) {
            ClickResult.Clicked -> TargetClick.Clicked(plan.window, plan.tapped.node)
            ClickResult.OutsideWindow -> TargetClick.Refused(AgentError.BadRequest(plan.outsideWindowMessage))
        }
    }
}
