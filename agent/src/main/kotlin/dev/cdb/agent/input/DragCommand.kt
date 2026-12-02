package dev.cdb.agent.input

import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.DRAG_MAX_DURATION_MS
import dev.cdb.protocol.request.DRAG_MAX_STEPS
import dev.cdb.protocol.request.DRAG_MAX_VIA_POINTS
import dev.cdb.protocol.request.DRAG_MIN_DURATION_MS
import dev.cdb.protocol.request.DRAG_MIN_STEPS
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal const val DRAG_CANCELLED_MESSAGE =
    "The client disconnected before the drag ended; the button was released early"

internal class DragCommand(
    private val edtTargetPointer: EdtTargetPointer,
    private val dragSteps: DragSteps,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val drag = command as Command.Drag
        if (drag.steps !in DRAG_MIN_STEPS..DRAG_MAX_STEPS) {
            return Outcome.Failure(AgentError.BadRequest(stepsOutOfRangeMessage(drag.steps)))
        }
        if (drag.durationMs !in DRAG_MIN_DURATION_MS..DRAG_MAX_DURATION_MS) {
            return Outcome.Failure(AgentError.BadRequest(durationOutOfRangeMessage(drag.durationMs)))
        }
        pathRefusal(drag)?.let { message -> return Outcome.Failure(AgentError.BadRequest(message)) }
        val request = PointerPairRequest(PointerEnds(drag.from, drag.to), drag.window, PRESS_GESTURE, drag.via)
        return edtTargetPointer.pointPair(request).toOutcome(edtTargetPointer.timeoutMessage) { pair ->
            answerForPair(pair, drag, client)
        }
    }

    private fun answerForPair(
        pair: TargetPair,
        drag: Command.Drag,
        client: ClientLink,
    ): Outcome =
        when (pair) {
            is TargetPair.Pointed -> answerAfterDrag(pair, drag, client)
            is TargetPair.Refused -> Outcome.Failure(pair.error)
            TargetPair.Abandoned -> Outcome.Failure(AgentError.Timeout(edtTargetPointer.timeoutMessage))
            TargetPair.FocusBeingAnnounced -> Outcome.Failure(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE))
        }

    private fun answerAfterDrag(
        pair: TargetPair.Pointed,
        drag: Command.Drag,
        client: ClientLink,
    ): Outcome {
        val motion = DragMotion(pair.viaLocations + pair.endLocation, drag.steps, drag.durationMs)
        return when (dragSteps.dragThenRelease(pair.pressed, motion, client)) {
            DragResult.Dropped -> Outcome.Success(CommandResult.Dragged(pair.from, pair.to))
            DragResult.ClientLeft -> Outcome.Failure(AgentError.Timeout(DRAG_CANCELLED_MESSAGE))
        }
    }

    private fun pathRefusal(drag: Command.Drag): String? {
        if (drag.via.size > DRAG_MAX_VIA_POINTS) {
            return "Dragging through ${drag.via.size} via points is more than $DRAG_MAX_VIA_POINTS"
        }
        val segments = drag.via.size + 1
        if (drag.steps >= segments) return null
        return "Dragging in ${drag.steps} steps is fewer than the $segments segments of the path"
    }

    private fun stepsOutOfRangeMessage(steps: Int): String =
        "Dragging in $steps steps is outside $DRAG_MIN_STEPS..$DRAG_MAX_STEPS steps"

    private fun durationOutOfRangeMessage(durationMs: Long): String =
        "Dragging over $durationMs ms is outside $DRAG_MIN_DURATION_MS..$DRAG_MAX_DURATION_MS ms"
}
