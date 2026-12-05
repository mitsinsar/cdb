package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.NodeChoice
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.chooseNode
import com.mitsinsar.cdb.agent.tree.closestIn
import com.mitsinsar.cdb.agent.tree.closestWindowTitles
import com.mitsinsar.cdb.agent.tree.elementNotFound
import com.mitsinsar.cdb.agent.tree.findMatches
import com.mitsinsar.cdb.agent.tree.indexOf
import com.mitsinsar.cdb.agent.tree.maskPasswords
import com.mitsinsar.cdb.agent.tree.outOfRangeError
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.tree.Point
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

private const val POINT_NAME = "The point"

internal const val PARTIAL_TREE_MESSAGE =
    "The window's tree was too large or busy to read in time, so the element may not have been reached. " +
        "Select one window with -w, or retry"

internal class PointerPlanner(
    private val treeReader: TreeReader,
    private val screenMenuBars: ScreenMenuBars,
    private val showingWindows: ShowingWindows,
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
        return pairOf(ends, PlannedEnds(fromPlan, toPlan))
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
                    missingElement(windowRead, target)
                }
            }

            is TapTarget.ByTag, is TapTarget.ByRole, is TapTarget.ByMark -> {
                planChosen(chooseNode(findMatches(windows, target), indexOf(target))) {
                    missingElement(windowRead, target)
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
                PointerPlan.Refused(outOfRangeError(choice))
            }
        }

    private fun planNode(node: UiNode): PointerPlan {
        val window = showingWindows.showingWindow(node.windowIndex) ?: return windowMissing(emptyList())
        val center = node.bounds.center
        val outsideMessage = "The element's centre ${pointText(center)} is outside its window"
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
        val window = showingWindows.showingWindow(windowTree.index) ?: return windowMissing(emptyList())
        val outsideMessage = outsideWindowMessage(POINT_NAME, point, windowTree.title)
        return PointerPlan.Aimed(window, point, node = null, outsideMessage)
    }

    private fun missingElement(
        windowRead: WindowRead.Windows,
        target: TapTarget,
    ): PointerPlan {
        val windows = windowRead.windows
        if (windowRead.isFocusBeingAnnounced) return PointerPlan.FocusBeingAnnounced
        if (!windowRead.isComplete) return PointerPlan.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE))
        val notFound = elementNotFound(closestIn(windows, target), windows)
        val miss = PointerPlan.Refused(notFound, screenMenuBarRefusal(windows, target, screenMenuBars) ?: notFound)
        if (!hasScrolledOutTarget(windows, target)) return miss
        return PointerPlan.ScrolledOut(miss)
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
    return "Pointing at ${pointText(point)} needs one window; ${windows.size} are showing: $titles. Select one."
}

private fun windowMissing(closestTitles: List<String>): PointerPlan =
    PointerPlan.Refused(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))

private fun badRequest(message: String): PointerPlan = PointerPlan.Refused(AgentError.BadRequest(message))
