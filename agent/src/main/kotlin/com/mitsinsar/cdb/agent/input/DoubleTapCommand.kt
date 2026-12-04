package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class DoubleTapCommand(
    private val edtTargetPointer: EdtTargetPointer,
    private val gesture: PointerGesture,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val doubleTap = command as Command.DoubleTap
        val request =
            PointerRequest(
                doubleTap.target,
                doubleTap.window,
                gesture,
                TargetWaitRequest(doubleTap.targetWaitMs, client),
            )
        val timeoutMessage = edtTargetPointer.timeoutMessage
        return edtTargetPointer.point(request).toOutcome(timeoutMessage) { point ->
            answerForPoint(point, timeoutMessage, CommandResult::DoubleTapped)
        }
    }
}
