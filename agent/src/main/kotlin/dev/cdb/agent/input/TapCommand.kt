package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtRun
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.Response.Outcome

internal class TapCommand(
    private val edtRunner: EdtRunner,
    private val tapPlanner: TapPlanner,
    private val clickSender: ClickSender,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val tap = command as Command.Tap
        return edtRunner.run { run -> findAndTap(tap, run) }.toOutcome(edtRunner.timeoutMessage) { outcome -> outcome }
    }

    private fun findAndTap(
        tap: Command.Tap,
        run: EdtRun,
    ): Outcome =
        when (val plan = tapPlanner.planTap(tap, run.deadlineNanos)) {
            is TapPlan.Click -> performClick(plan, run)
            is TapPlan.Refused -> Outcome.Failure(plan.error)
        }

    private fun performClick(
        plan: TapPlan.Click,
        run: EdtRun,
    ): Outcome {
        if (run.isAbandoned) return Outcome.Failure(AgentError.Timeout(edtRunner.timeoutMessage))
        return when (clickSender.click(plan.window, plan.point)) {
            ClickResult.Clicked -> Outcome.Success(plan.tapped)
            ClickResult.OutsideWindow -> Outcome.Failure(AgentError.BadRequest(plan.outsideWindowMessage))
        }
    }
}
