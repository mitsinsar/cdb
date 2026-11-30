package dev.cdb.agent.input

import dev.cdb.agent.tree.NodeChoice
import dev.cdb.agent.tree.TreeReader
import dev.cdb.agent.tree.WindowRead
import dev.cdb.agent.tree.chooseNode
import dev.cdb.agent.tree.closestIn
import dev.cdb.agent.tree.closestWindowTitles
import dev.cdb.agent.tree.findMatches
import dev.cdb.agent.tree.findShowingWindow
import dev.cdb.agent.tree.indexOf
import dev.cdb.agent.tree.maskPasswords
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal const val PARTIAL_TREE_MESSAGE =
    "The window's tree was too large or busy to read in time, so the element may not have been reached. " +
        "Select one window with -w, or retry"

internal class PointerPlanner(
    private val treeReader: TreeReader,
) {
    fun plan(
        target: TapTarget,
        window: WindowSelector?,
        answerDeadlineNanos: Long,
    ): PointerPlan =
        planInRead(treeReader.readWindows(window, answerDeadlineNanos), window) { windowRead ->
            planIn(windowRead, target)
        }

    fun planPair(
        ends: PointerEnds,
        window: WindowSelector?,
        answerDeadlineNanos: Long,
    ): PointerPairPlan {
        val windowRead = treeReader.readWindows(window, answerDeadlineNanos)
        val fromPlan = planInRead(windowRead, window) { windows -> planIn(windows, ends.from) }
        val toPlan = planInRead(windowRead, window) { windows -> planIn(windows, ends.to) }
        return pairOf(fromPlan, toPlan)
    }

    fun planWindowCentre(
        window: WindowSelector?,
        answerDeadlineNanos: Long,
    ): PointerPlan =
        planInRead(treeReader.readWindows(window, answerDeadlineNanos), window) { windowRead ->
            planCentreOf(windowRead.windows.firstOrNull())
        }

    private fun planCentreOf(windowTree: WindowTree?): PointerPlan {
        val firstWindow = windowTree ?: return windowMissing(emptyList())
        return planPointIn(firstWindow, firstWindow.root.bounds.center)
    }

    private fun planIn(
        windowRead: WindowRead.Windows,
        target: TapTarget,
    ): PointerPlan {
        val windows = windowRead.windows
        return when (target) {
            is TapTarget.At -> {
                planAt(windows, target)
            }

            is TapTarget.ByText -> {
                planChosen(chooseNode(findMatches(windows, target), target.index)) {
                    missingElement(windowRead) { closestIn(windows, target) }
                }
            }

            is TapTarget.ByTag, is TapTarget.ByRole -> {
                planChosen(chooseNode(findMatches(windows, target), indexOf(target))) {
                    missingElement(windowRead) { closestIn(windows, target) }
                }
            }
        }
    }

    private fun planChosen(
        choice: NodeChoice,
        whenMissing: () -> PointerPlan,
    ): PointerPlan =
        when (choice) {
            is NodeChoice.Chosen -> {
                planNode(maskPasswords(choice.node))
            }

            NodeChoice.NoMatch -> {
                whenMissing()
            }

            is NodeChoice.Ambiguous -> {
                PointerPlan.Refused(AgentError.Ambiguous(choice.matches.map(::maskPasswords)))
            }

            is NodeChoice.IndexOutOfRange -> {
                badRequest(
                    "Index ${choice.index} is out of range; ${choice.matchCount} elements match",
                )
            }
        }

    private fun planNode(node: UiNode): PointerPlan {
        val window = findShowingWindow(node.windowIndex) ?: return windowMissing(emptyList())
        val center = node.bounds.center
        val outsideMessage = "The element's centre ${describe(center)} is outside its window"
        return PointerPlan.Aimed(window, center, node, outsideMessage)
    }

    private fun planAt(
        windows: List<WindowTree>,
        target: TapTarget.At,
    ): PointerPlan {
        val point = Point(target.x, target.y)
        if (windows.size > 1) return badRequest(severalWindowsMessage(windows, point))
        val windowTree = windows.singleOrNull() ?: return windowMissing(emptyList())
        return planPointIn(windowTree, point)
    }

    private fun planPointIn(
        windowTree: WindowTree,
        point: Point,
    ): PointerPlan {
        val window = findShowingWindow(windowTree.index) ?: return windowMissing(emptyList())
        val outsideMessage = "${describe(point)} is outside the window \"${windowTree.title}\""
        return PointerPlan.Aimed(window, point, node = null, outsideMessage)
    }

    private fun missingElement(
        windowRead: WindowRead.Windows,
        closest: () -> List<String>,
    ): PointerPlan {
        if (windowRead.isFocusBeingAnnounced) return PointerPlan.FocusBeingAnnounced
        if (!windowRead.isComplete) return PointerPlan.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE))
        return PointerPlan.Refused(AgentError.NotFound(closest(), MissingSubject.ELEMENT))
    }
}

private fun planInRead(
    windowRead: WindowRead,
    window: WindowSelector?,
    planWindows: (WindowRead.Windows) -> PointerPlan,
): PointerPlan =
    when (windowRead) {
        is WindowRead.Windows -> planWindows(windowRead)
        is WindowRead.NoWindowMatches -> windowMissing(closestWindowTitles(windowRead.showingTitles, window))
    }

private fun severalWindowsMessage(
    windows: List<WindowTree>,
    point: Point,
): String {
    val titles = windows.joinToString(", ") { window -> "\"${window.title}\"" }
    return "Pointing at ${describe(point)} needs one window; ${windows.size} are showing: $titles. Select one."
}

private fun describe(point: Point): String = "${point.x},${point.y}"

private fun windowMissing(closestTitles: List<String>): PointerPlan =
    PointerPlan.Refused(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))

private fun badRequest(message: String): PointerPlan = PointerPlan.Refused(AgentError.BadRequest(message))
