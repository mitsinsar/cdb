package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class RightClickCommand(
    private val inViewPointer: InViewPointer,
    private val gesture: PointerGesture,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val rightClick = command as Command.RightClick
        val request =
            PointerRequest(
                rightClick.target,
                rightClick.window,
                gesture,
                TargetWaitRequest(rightClick.targetWaitMs, client),
                rightClick.scrollIntoView,
            )
        val timeoutMessage = inViewPointer.timeoutMessage
        return inViewPointer.point(request).toOutcome(timeoutMessage) { point ->
            answerForPoint(point, timeoutMessage, CommandResult::RightClicked)
        }
    }
}
