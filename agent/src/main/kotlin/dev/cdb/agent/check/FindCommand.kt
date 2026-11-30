package dev.cdb.agent.check

import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.input.PARTIAL_TREE_MESSAGE
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.tree.EdtTreeReader
import dev.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import dev.cdb.agent.tree.NodeChoice
import dev.cdb.agent.tree.WindowRead
import dev.cdb.agent.tree.chooseNode
import dev.cdb.agent.tree.closestIn
import dev.cdb.agent.tree.closestWindowTitles
import dev.cdb.agent.tree.findMatches
import dev.cdb.agent.tree.indexOf
import dev.cdb.agent.tree.maskPasswords
import dev.cdb.agent.tree.outOfRangeError
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response.Outcome
import dev.cdb.protocol.tree.UiNode

internal class FindCommand(
    private val edtTreeReader: EdtTreeReader,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val find = command as Command.Find
        return edtTreeReader
            .read(find.window)
            .toOutcome(edtTreeReader.timeoutMessage) { windowRead -> answer(windowRead, find) }
    }

    private fun answer(
        windowRead: WindowRead,
        find: Command.Find,
    ): Outcome =
        when (windowRead) {
            is WindowRead.Windows -> {
                answerIn(windowRead, find.target)
            }

            is WindowRead.NoWindowMatches -> {
                val closestTitles = closestWindowTitles(windowRead.showingTitles, find.window)
                Outcome.Failure(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))
            }
        }

    private fun answerIn(
        windowRead: WindowRead.Windows,
        target: TapTarget,
    ): Outcome {
        val matches = findMatches(windowRead.windows, target)
        return when (val choice = chooseNode(matches, indexOf(target))) {
            is NodeChoice.Chosen -> found(listOf(choice.node))
            is NodeChoice.Ambiguous -> found(choice.matches)
            is NodeChoice.IndexOutOfRange -> Outcome.Failure(outOfRangeError(choice))
            NodeChoice.NoMatch -> missing(windowRead, target)
        }
    }

    private fun found(nodes: List<UiNode>): Outcome =
        Outcome.Success(CommandResult.Matches(nodes.map { node -> maskPasswords(node).copy(children = emptyList()) }))

    private fun missing(
        windowRead: WindowRead.Windows,
        target: TapTarget,
    ): Outcome {
        if (windowRead.isFocusBeingAnnounced) return Outcome.Failure(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE))
        if (!windowRead.isComplete) return Outcome.Failure(AgentError.Timeout(PARTIAL_TREE_MESSAGE))
        return Outcome.Failure(AgentError.NotFound(closestIn(windowRead.windows, target), MissingSubject.ELEMENT))
    }
}
