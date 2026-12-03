package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class DumpCommand(
    private val edtTreeReader: EdtTreeReader,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val selector = (command as Command.Dump).window
        return edtTreeReader
            .read(selector)
            .toOutcome(edtTreeReader.timeoutMessage) { windowRead -> answer(windowRead, selector) }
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

    private fun treeResultOf(windowRead: WindowRead.Windows): CommandResult.TreeResult {
        val isComplete = windowRead.isComplete && !windowRead.isFocusBeingAnnounced
        return CommandResult.TreeResult(windowRead.windows.map(::maskWindow), windowRead.hasTestTags, isComplete)
    }
}
