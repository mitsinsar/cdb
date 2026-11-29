package dev.cdb.agent.info

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import java.awt.Window

internal class InfoCommand(
    private val agentVersion: String,
    private val commands: List<String>,
    private val edtRunner: EdtRunner,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome =
        edtRunner.run { countShowingWindows() }.toOutcome(edtRunner.timeoutMessage) { windowCount ->
            Outcome.Success(CommandResult.InfoResult(agentVersion, windowCount, commands, isUiStarted = true))
        }

    private fun countShowingWindows(): Int = Window.getWindows().count { window -> window.isShowing }
}
