package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class TapCommand(
    private val edtTargetPointer: EdtTargetPointer,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val tap = command as Command.Tap
        val request = PointerRequest(tap.target, tap.window, TAP_GESTURE, TargetWaitRequest(tap.targetWaitMs, client))
        val timeoutMessage = edtTargetPointer.timeoutMessage
        return edtTargetPointer.point(request).toOutcome(timeoutMessage) { point ->
            answerForPoint(point, timeoutMessage, CommandResult::Tapped)
        }
    }
}
