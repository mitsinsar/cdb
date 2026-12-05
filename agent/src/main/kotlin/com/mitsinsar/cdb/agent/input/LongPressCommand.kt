package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_MAX_MS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_MIN_MS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal const val LONG_PRESS_CANCELLED_MESSAGE =
    "The client disconnected before the press was released; it was released early"

internal class LongPressCommand(
    private val inViewPointer: InViewPointer,
    private val heldPress: HeldPress,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val longPress = command as Command.LongPress
        if (longPress.holdMs !in LONG_PRESS_MIN_MS..LONG_PRESS_MAX_MS) {
            return Outcome.Failure(AgentError.BadRequest(holdOutOfRangeMessage(longPress.holdMs)))
        }
        val request =
            PointerRequest(
                longPress.target,
                longPress.window,
                PRESS_GESTURE,
                TargetWaitRequest(longPress.targetWaitMs, client),
                longPress.scrollIntoView,
            )
        return inViewPointer.point(request).toOutcome(inViewPointer.timeoutMessage) { point ->
            answerAfterHold(point, longPress.holdMs, client)
        }
    }

    private fun answerAfterHold(
        point: TargetPoint,
        holdMs: Long,
        client: ClientLink,
    ): Outcome {
        if (point !is TargetPoint.Pointed) {
            return answerForPoint(point, inViewPointer.timeoutMessage, CommandResult::LongPressed)
        }
        return when (heldPress.holdThenRelease(point.pointer, holdMs, client)) {
            HoldResult.Released -> Outcome.Success(CommandResult.LongPressed(point.node, point.scrolledSteps))
            HoldResult.ClientLeft -> Outcome.Failure(AgentError.Timeout(LONG_PRESS_CANCELLED_MESSAGE))
        }
    }

    private fun holdOutOfRangeMessage(holdMs: Long): String =
        "Hold for $holdMs ms is outside $LONG_PRESS_MIN_MS..$LONG_PRESS_MAX_MS ms"
}
