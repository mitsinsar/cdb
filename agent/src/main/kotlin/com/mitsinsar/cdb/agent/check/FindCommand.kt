package com.mitsinsar.cdb.agent.check

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.input.countScrolledOutMatches
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.agent.tree.NodeChoice
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.chooseMatchByIndex
import com.mitsinsar.cdb.agent.tree.closestIn
import com.mitsinsar.cdb.agent.tree.elementOnlyScrolledOut
import com.mitsinsar.cdb.agent.tree.findMatches
import com.mitsinsar.cdb.agent.tree.indexOf
import com.mitsinsar.cdb.agent.tree.maskedLeaf
import com.mitsinsar.cdb.agent.tree.outOfRangeError
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.tree.UiNode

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
                missingWindow(windowRead, find.window)
            }
        }

    private fun answerIn(
        windowRead: WindowRead.Windows,
        target: TapTarget,
    ): Outcome {
        val matches = findMatches(windowRead.windows, target)
        return when (val choice = chooseMatchByIndex(matches, indexOf(target))) {
            is NodeChoice.Chosen -> found(listOf(choice.node))
            is NodeChoice.Ambiguous -> found(choice.matches)
            is NodeChoice.IndexOutOfRange -> Outcome.Failure(outOfRangeError(choice))
            NodeChoice.NoMatch -> missingOrScrolledOut(windowRead, target)
        }
    }

    private fun missingOrScrolledOut(
        windowRead: WindowRead.Windows,
        target: TapTarget,
    ): Outcome {
        val closest = closestIn(windowRead.windows, target)
        val scrolledOutCount = countScrolledOutMatches(windowRead.windows, target)
        if (scrolledOutCount == 0 || windowRead.isFocusBeingAnnounced) return missingElement(windowRead, closest)
        return Outcome.Failure(elementOnlyScrolledOut(closest, scrolledOutCount))
    }

    private fun found(nodes: List<UiNode>): Outcome =
        Outcome.Success(CommandResult.Matches(nodes.map { node -> maskedLeaf(node) }))
}
