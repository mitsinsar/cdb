package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.SCROLL_MAX_STEPS
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

private const val SCROLL_MIN_STEPS = 1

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
        return pointAtContainer(scroll).toOutcome(edtTargetPointer.timeoutMessage) { point ->
            answerAfterScroll(point, scroll, client)
        }
    }

    private fun pointAtContainer(scroll: Command.Scroll): EdtOutcome<TargetPoint> {
        val container =
            scroll.container ?: return edtTargetPointer.pointAtWindowCentre(scroll.window, POINT_ONLY_GESTURE)
        return edtTargetPointer.point(PointerRequest(container, scroll.window, POINT_ONLY_GESTURE))
    }

    private fun answerAfterScroll(
        point: TargetPoint,
        scroll: Command.Scroll,
        client: ClientLink,
    ): Outcome {
        if (point !is TargetPoint.Pointed) {
            return answerForPoint(point, edtTargetPointer.timeoutMessage) { node ->
                CommandResult.Scrolled(node, scroll.steps)
            }
        }
        return when (
            val result =
                wheelSteps.scroll(
                    point.pointer,
                    WheelScroll(scroll.direction, scroll.steps),
                    client,
                )
        ) {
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
