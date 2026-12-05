package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_VIA_POINTS
import com.mitsinsar.cdb.protocol.request.DRAG_MIN_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_MIN_STEPS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal const val DRAG_CANCELLED_MESSAGE =
    "The client disconnected before the drag ended; the button was released early"

internal class DragCommand(
    private val inViewPointer: InViewPointer,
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
        val ends = PointerEnds(drag.from, drag.to)
        val targetWait = TargetWaitRequest(drag.targetWaitMs, client)
        val request = PointerPairRequest(ends, drag.window, PRESS_GESTURE, drag.via, targetWait, drag.scrollIntoView)
        return inViewPointer.pointPair(request).toOutcome(inViewPointer.timeoutMessage) { pair ->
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
            is TargetPair.ScrolledOut -> Outcome.Failure(stillScrolledOutError(0))
            TargetPair.Abandoned -> Outcome.Failure(AgentError.Timeout(inViewPointer.timeoutMessage))
            TargetPair.FocusBeingAnnounced -> Outcome.Failure(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE))
        }

    private fun answerAfterDrag(
        pair: TargetPair.Pointed,
        drag: Command.Drag,
        client: ClientLink,
    ): Outcome {
        val motion = DragMotion(pair.viaLocations + pair.endLocation, drag.steps, drag.durationMs)
        return when (dragSteps.dragThenRelease(pair.pressed, motion, client)) {
            DragResult.Dropped -> Outcome.Success(CommandResult.Dragged(pair.from, pair.to, pair.scrolledSteps))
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
