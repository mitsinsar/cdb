package dev.cdb.agent.input

import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal class TapCommand(
    private val edtTargetPointer: EdtTargetPointer,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val tap = command as Command.Tap
        val request = PointerRequest(tap.target, tap.window, TAP_GESTURE)
        val timeoutMessage = edtTargetPointer.timeoutMessage
        return edtTargetPointer.point(request).toOutcome(timeoutMessage) { point ->
            answerForPoint(point, timeoutMessage, CommandResult::Tapped)
        }
    }
}
