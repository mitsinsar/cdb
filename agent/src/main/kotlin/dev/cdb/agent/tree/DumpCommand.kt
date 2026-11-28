package dev.cdb.agent.tree

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import dev.cdb.protocol.tree.WindowTree

internal class DumpCommand(
    private val edtRunner: EdtRunner,
    private val treeReader: TreeReader,
) : CommandHandler {
    override fun handle(command: Command): Outcome {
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
                Outcome.Success(treeResultOf(windowRead.windows))
            }

            is WindowRead.NoWindowMatches -> {
                Outcome.Failure(AgentError.NotFound(closestWindowTitles(windowRead.showingTitles, selector)))
            }
        }

    private fun treeResultOf(windows: List<WindowTree>): CommandResult.TreeResult =
        CommandResult.TreeResult(windows.map(::maskWindow), hasTestTags = false)

    private fun maskWindow(window: WindowTree): WindowTree = window.copy(root = maskPasswords(window.root))
}
