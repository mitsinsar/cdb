package com.mitsinsar.cdb.agent.info

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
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
