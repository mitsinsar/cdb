package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.edt.EdtRun
import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.window.WindowCommandSetup
import com.mitsinsar.cdb.agent.window.WindowHandle
import com.mitsinsar.cdb.agent.window.describeWindows
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.window.WindowInfo
import java.awt.event.InvocationEvent
import javax.swing.JMenuItem

internal class InvokeMenuCommand(
    private val setup: WindowCommandSetup,
    private val showing: () -> List<WindowHandle>,
) : CommandHandler {
    private val edtRunner = setup.edtRunner

    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val request = command as Command.InvokeMenu
        return setup.settle
            .awaitAfter { edtRunner.run { run -> invoke(request, run) } }
            .toOutcome(edtRunner.timeoutMessage) { outcome -> outcome }
    }

    private fun invoke(
        request: Command.InvokeMenu,
        run: EdtRun,
    ): Outcome =
        when (val choice = chooseMenuWindow(describeWindows(showing()), request.window)) {
            is MenuWindowChoice.Chosen -> invokeIn(choice, request.path, run)
            is MenuWindowChoice.Miss -> Outcome.Failure(choice.error)
        }

    private fun invokeIn(
        choice: MenuWindowChoice.Chosen,
        path: List<String>,
        run: EdtRun,
    ): Outcome {
        val contents = readMenuBar(choice.menuBar)
        val match = matchMenuPath(contents.menus, path)
        if (match !is MenuPathMatch.Item) return answerFor(choice.window.info, match)
        if (!run.tryCommit()) return Outcome.Failure(AgentError.Timeout(edtRunner.timeoutMessage))
        postClick(contents.itemAt(match.path))
        return answerFor(choice.window.info, match)
    }

    // Posted rather than clicked in this step: an item that opens a modal dialog would hold the step, and so the
    // command, until that dialog closed.
    private fun postClick(item: JMenuItem) = setup.post(InvocationEvent(item) { item.doClick(0) })
}

private fun answerFor(
    window: WindowInfo,
    match: MenuPathMatch,
): Outcome =
    when (match) {
        is MenuPathMatch.Item -> Outcome.Success(CommandResult.MenuInvoked(window, match.path, match.entry))
        is MenuPathMatch.Missing -> Outcome.Failure(AgentError.NotFound(match.closest, MissingSubject.MENU))
        is MenuPathMatch.EndsOnMenu -> Outcome.Failure(AgentError.BadRequest(pathEndsOnMenuText(match.menu)))
        is MenuPathMatch.Disabled -> Outcome.Failure(AgentError.BadRequest(disabledItemText(match.entry.name)))
    }
