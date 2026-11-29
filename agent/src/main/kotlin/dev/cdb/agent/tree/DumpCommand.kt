package dev.cdb.agent.tree

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response.Outcome
import dev.cdb.protocol.tree.WindowTree

internal class DumpCommand(
    private val edtRunner: EdtRunner,
    private val treeReader: TreeReader,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val selector = (command as Command.Dump).window
        return edtRunner
            .run { run ->
                treeReader.readWindows(selector, run.deadlineNanos)
            }.toOutcome(edtRunner.timeoutMessage) { windowRead ->
                answer(windowRead, selector)
            }
    }

    private fun answer(
        windowRead: WindowRead,
        selector: WindowSelector?,
    ): Outcome =
        when (windowRead) {
            is WindowRead.Windows -> {
                Outcome.Success(treeResultOf(windowRead))
            }

            is WindowRead.NoWindowMatches -> {
                val closestTitles = closestWindowTitles(windowRead.showingTitles, selector)
                Outcome.Failure(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))
            }
        }

    private fun treeResultOf(windowRead: WindowRead.Windows): CommandResult.TreeResult =
        CommandResult.TreeResult(windowRead.windows.map(::maskWindow), windowRead.hasTestTags, windowRead.isComplete)

    private fun maskWindow(window: WindowTree): WindowTree = window.copy(root = maskPasswords(window.root))
}
