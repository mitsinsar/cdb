package dev.cdb.agent.input

import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal class DoubleTapCommand(
    private val edtTargetPointer: EdtTargetPointer,
    private val gesture: PointerGesture,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val doubleTap = command as Command.DoubleTap
        val request = PointerRequest(doubleTap.target, doubleTap.window, gesture)
        val timeoutMessage = edtTargetPointer.timeoutMessage
        return edtTargetPointer.point(request).toOutcome(timeoutMessage) { point ->
            answerForPoint(point, timeoutMessage, CommandResult::DoubleTapped)
        }
    }
}
