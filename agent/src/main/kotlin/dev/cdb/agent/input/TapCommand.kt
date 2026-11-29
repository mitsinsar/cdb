package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal class TapCommand(
    private val edtRunner: EdtRunner,
    private val targetClicker: TargetClicker,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val tap = command as Command.Tap
        return edtRunner
            .run { run -> targetClicker.click(tap, run) }
            .toOutcome(edtRunner.timeoutMessage, ::answerFor)
    }

    private fun answerFor(click: TargetClick): Outcome =
        when (click) {
            is TargetClick.Clicked -> Outcome.Success(CommandResult.Tapped(click.node))
            is TargetClick.Refused -> Outcome.Failure(click.error)
            TargetClick.Abandoned -> Outcome.Failure(AgentError.Timeout(edtRunner.timeoutMessage))
        }
}
