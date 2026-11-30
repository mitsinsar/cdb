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
    private val announcement: InfoAnnouncement,
    private val edtRunner: EdtRunner,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome =
        edtRunner.run { countShowingWindows() }.toOutcome(edtRunner.timeoutMessage) { windowCount ->
            Outcome.Success(
                CommandResult.InfoResult(
                    announcement.agentVersion,
                    windowCount,
                    announcement.commands,
                    isUiStarted = true,
                    features = announcement.features,
                ),
            )
        }

    private fun countShowingWindows(): Int = Window.getWindows().count { window -> window.isShowing }
}
