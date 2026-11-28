package dev.cdb.agent.input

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
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal class TapPlanner(
    private val treeReader: TreeReader,
) {
    fun planTap(
        tap: Command.Tap,
        answerDeadlineNanos: Long,
    ): TapPlan =
        when (val windowRead = treeReader.readWindows(tap.window, answerDeadlineNanos)) {
            is WindowRead.Windows -> planIn(windowRead.windows, tap.target)
            is WindowRead.NoWindowMatches -> windowMissing(closestWindowTitles(windowRead.showingTitles, tap.window))
        }

    private fun planIn(
        windows: List<WindowTree>,
        target: TapTarget,
    ): TapPlan =
        when (target) {
            is TapTarget.At -> {
                planAt(windows, target)
            }

            is TapTarget.ByText -> {
                planChosen(chooseNode(findMatches(windows, target), target.index)) {
                    closestMatches(windows, target.text)
                }
            }

            is TapTarget.ByTag -> {
                planChosen(chooseNode(findMatches(windows, target), target.index)) {
                    closestTags(windows, target.tag)
                }
            }
        }

    private fun planChosen(
        choice: NodeChoice,
        closest: () -> List<String>,
    ): TapPlan =
        when (choice) {
            is NodeChoice.Chosen -> {
                planNode(maskPasswords(choice.node))
            }

            NodeChoice.NoMatch -> {
                elementMissing(closest())
            }

            is NodeChoice.Ambiguous -> {
                TapPlan.Refused(AgentError.Ambiguous(choice.matches.map(::maskPasswords)))
            }

            is NodeChoice.IndexOutOfRange -> {
                badRequest(
                    "Index ${choice.index} is out of range; ${choice.matchCount} elements match",
                )
            }
        }

    private fun planNode(node: UiNode): TapPlan {
        val window = findShowingWindow(node.windowIndex) ?: return windowMissing(emptyList())
        val center = node.bounds.center
        val outsideMessage = "The element's centre ${describe(center)} is outside its window"
        return TapPlan.Click(window, center, CommandResult.Tapped(node), outsideMessage)
    }

    private fun planAt(
        windows: List<WindowTree>,
        target: TapTarget.At,
    ): TapPlan {
        val point = Point(target.x, target.y)
        if (windows.size > 1) return badRequest(severalWindowsMessage(windows, point))
        val windowTree = windows.singleOrNull() ?: return windowMissing(emptyList())
        val window = findShowingWindow(windowTree.index) ?: return windowMissing(emptyList())
        val outsideMessage = "${describe(point)} is outside the window \"${windowTree.title}\""
        return TapPlan.Click(window, point, CommandResult.Tapped(node = null), outsideMessage)
    }

    private fun severalWindowsMessage(
        windows: List<WindowTree>,
        point: Point,
    ): String {
        val titles = windows.joinToString(", ") { window -> "\"${window.title}\"" }
        return "Tapping at ${describe(point)} needs one window; ${windows.size} are showing: $titles. Select one."
    }

    private fun describe(point: Point): String = "${point.x},${point.y}"

    private fun windowMissing(closestTitles: List<String>): TapPlan =
        TapPlan.Refused(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))

    private fun elementMissing(closest: List<String>): TapPlan =
        TapPlan.Refused(AgentError.NotFound(closest, MissingSubject.ELEMENT))

    private fun badRequest(message: String): TapPlan = TapPlan.Refused(AgentError.BadRequest(message))
}
