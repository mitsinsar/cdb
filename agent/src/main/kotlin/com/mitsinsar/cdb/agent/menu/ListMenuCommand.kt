package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.window.WindowHandle
import com.mitsinsar.cdb.agent.window.describeWindows
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class ListMenuCommand(
    private val edtRunner: EdtRunner,
    private val showing: () -> List<WindowHandle>,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val request = command as Command.ListMenu
        return edtRunner.run { list(request) }.toOutcome(edtRunner.timeoutMessage) { outcome -> outcome }
    }

    private fun list(request: Command.ListMenu): Outcome =
        when (val choice = chooseMenuWindow(describeWindows(showing()), request.window)) {
            is MenuWindowChoice.Chosen -> {
                Outcome.Success(CommandResult.MenuList(choice.window.info, readMenuBar(choice.menuBar).menus))
            }

            is MenuWindowChoice.Miss -> {
                Outcome.Failure(choice.error)
            }
        }
}
