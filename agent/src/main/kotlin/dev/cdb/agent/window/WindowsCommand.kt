package dev.cdb.agent.window

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal class WindowsCommand(
    private val edtRunner: EdtRunner,
    private val showing: () -> List<WindowHandle>,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome =
        edtRunner.run { describeWindows(showing()) }.toOutcome(edtRunner.timeoutMessage) { described ->
            Outcome.Success(CommandResult.WindowList(described.map { window -> window.info }))
        }
}
