package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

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
