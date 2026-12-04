package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class HoverCommand(
    private val edtTargetPointer: EdtTargetPointer,
    private val gesture: PointerGesture,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val hover = command as Command.Hover
        val request = PointerRequest(hover.target, hover.window, gesture, TargetWaitRequest(hover.targetWaitMs, client))
        val timeoutMessage = edtTargetPointer.timeoutMessage
        return edtTargetPointer.point(request).toOutcome(timeoutMessage) { point ->
            answerForPoint(point, timeoutMessage, CommandResult::Hovered)
        }
    }
}
