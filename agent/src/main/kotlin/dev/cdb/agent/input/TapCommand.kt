package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.tree.NodeChoice
import dev.cdb.agent.tree.TreeReader
import dev.cdb.agent.tree.WindowRead
import dev.cdb.agent.tree.chooseNode
import dev.cdb.agent.tree.closestMatches
import dev.cdb.agent.tree.closestTags
import dev.cdb.agent.tree.closestWindowTitles
import dev.cdb.agent.tree.findMatches
import dev.cdb.agent.tree.findShowingWindow
import dev.cdb.agent.tree.maskPasswords
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal class TapCommand(
    private val edtRunner: EdtRunner,
    private val treeReader: TreeReader,
    private val clickSender: ClickSender,
) : CommandHandler {
    override fun handle(command: Command): Outcome {
        val tap = command as Command.Tap
        return edtRunner.run { findAndTap(tap) }.toOutcome(edtRunner.timeoutMessage) { outcome -> outcome }
    }

    private fun findAndTap(tap: Command.Tap): Outcome =
        when (val windowRead = treeReader.readWindows(tap.window)) {
            is WindowRead.Windows -> tapIn(windowRead.windows, tap.target)
            is WindowRead.NoWindowMatches -> notFound(closestWindowTitles(windowRead.showingTitles, tap.window))
        }

    private fun tapIn(
        windows: List<WindowTree>,
        target: TapTarget,
    ): Outcome =
        when (target) {
            is TapTarget.At -> {
                tapAt(windows, target)
            }

            is TapTarget.ByText -> {
                tapChosen(chooseNode(findMatches(windows, target), target.index)) {
                    closestMatches(windows, target.text)
                }
            }

            is TapTarget.ByTag -> {
                tapChosen(chooseNode(findMatches(windows, target), target.index)) {
                    closestTags(windows, target.tag)
                }
            }
        }

    private fun tapChosen(
        choice: NodeChoice,
        closest: () -> List<String>,
    ): Outcome =
        when (choice) {
            is NodeChoice.Chosen -> {
                tapNode(maskPasswords(choice.node))
            }

            NodeChoice.NoMatch -> {
                notFound(closest())
            }

            is NodeChoice.Ambiguous -> {
                Outcome.Failure(AgentError.Ambiguous(choice.matches.map(::maskPasswords)))
            }

            is NodeChoice.IndexOutOfRange -> {
                badRequest(
                    "Index ${choice.index} is out of range; ${choice.matchCount} elements match",
                )
            }
        }

    private fun tapNode(node: UiNode): Outcome {
        val window = findShowingWindow(node.windowIndex) ?: return notFound(emptyList())
        val center = node.bounds.center
        return when (clickSender.click(window, center)) {
            ClickResult.Clicked -> Outcome.Success(CommandResult.Tapped(node))
            ClickResult.OutsideWindow -> badRequest("The element's centre ${describe(center)} is outside its window")
        }
    }

    private fun tapAt(
        windows: List<WindowTree>,
        target: TapTarget.At,
    ): Outcome {
        val point = Point(target.x, target.y)
        if (windows.size > 1) return badRequest(severalWindowsMessage(windows, point))
        val windowTree = windows.singleOrNull() ?: return notFound(emptyList())
        val window = findShowingWindow(windowTree.index) ?: return notFound(emptyList())
        return when (clickSender.click(window, point)) {
            ClickResult.Clicked -> Outcome.Success(CommandResult.Tapped(node = null))
            ClickResult.OutsideWindow -> badRequest("${describe(point)} is outside the window \"${windowTree.title}\"")
        }
    }

    private fun severalWindowsMessage(
        windows: List<WindowTree>,
        point: Point,
    ): String {
        val titles = windows.joinToString(", ") { window -> "\"${window.title}\"" }
        return "Tapping at ${describe(point)} needs one window; ${windows.size} are showing: $titles. Select one."
    }

    private fun describe(point: Point): String = "${point.x},${point.y}"

    private fun notFound(closest: List<String>): Outcome = Outcome.Failure(AgentError.NotFound(closest))

    private fun badRequest(message: String): Outcome = Outcome.Failure(AgentError.BadRequest(message))
}
