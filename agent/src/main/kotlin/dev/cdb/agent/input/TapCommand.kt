package dev.cdb.agent.input

import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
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
        return edtTargetPointer.point(request).toOutcome(edtTargetPointer.timeoutMessage, ::answerFor)
    }

    private fun answerFor(point: TargetPoint): Outcome =
        when (point) {
            is TargetPoint.Pointed -> Outcome.Success(CommandResult.Tapped(point.node))
            is TargetPoint.Refused -> Outcome.Failure(point.error)
            TargetPoint.Abandoned -> Outcome.Failure(AgentError.Timeout(edtTargetPointer.timeoutMessage))
            TargetPoint.FocusBeingAnnounced -> Outcome.Failure(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE))
        }
}
