package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SCROLL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_MIN_STEPS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class ScrollCommand(
    private val edtTargetPointer: EdtTargetPointer,
    private val wheelSteps: WheelSteps,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val scroll = command as Command.Scroll
        if (scroll.steps !in SCROLL_MIN_STEPS..SCROLL_MAX_STEPS) {
            return Outcome.Failure(AgentError.BadRequest(stepsOutOfRangeMessage(scroll.steps)))
        }
        val timeoutMessage = edtTargetPointer.timeoutMessage
        val point =
            edtTargetPointer.pointAtContainer(
                scroll.container,
                scroll.window,
                TargetWaitRequest(scroll.targetWaitMs, client),
            )
        return point.toOutcome(timeoutMessage) { containerPoint ->
            answerAfterPointing(
                containerPoint,
                timeoutMessage,
            ) { pointed -> answerAfterScroll(pointed, scroll, client) }
        }
    }

    private fun answerAfterScroll(
        point: TargetPoint.Pointed,
        scroll: Command.Scroll,
        client: ClientLink,
    ): Outcome {
        val result = wheelSteps.scroll(scrolledPaneOf(point), WheelScroll(scroll.direction, scroll.steps), client)
        return when (result) {
            is WheelResult.Scrolled -> Outcome.Success(CommandResult.Scrolled(point.node, result.steps))
            is WheelResult.ClientLeft -> Outcome.Failure(AgentError.Timeout(clientLeftMessage(result.steps, scroll)))
        }
    }

    private fun stepsOutOfRangeMessage(steps: Int): String =
        "Scrolling $steps steps is outside $SCROLL_MIN_STEPS..$SCROLL_MAX_STEPS steps"

    private fun clientLeftMessage(
        stepsDone: Int,
        scroll: Command.Scroll,
    ): String = "The client disconnected after $stepsDone of ${scroll.steps} scroll steps"
}
