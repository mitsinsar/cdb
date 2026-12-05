package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import com.mitsinsar.cdb.agent.tree.NodeChoice
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.chooseNode
import com.mitsinsar.cdb.agent.tree.closestIn
import com.mitsinsar.cdb.agent.tree.closestWindowTitles
import com.mitsinsar.cdb.agent.tree.elementNotFound
import com.mitsinsar.cdb.agent.tree.findMatches
import com.mitsinsar.cdb.agent.tree.indexOf
import com.mitsinsar.cdb.agent.tree.maskPasswords
import com.mitsinsar.cdb.agent.tree.outOfRangeError
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.isWaitableMiss
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.Point
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal data class PanePoint(
    val windowIndex: Int,
    val point: Point,
)

internal sealed interface IntoViewSight {
    data class InView(
        val node: UiNode,
    ) : IntoViewSight

    data class OutOfView(
        val node: UiNode,
        val direction: ScrollDirection,
        val panePoint: PanePoint,
    ) : IntoViewSight

    data object Stuck : IntoViewSight

    data class Lost(
        val error: AgentError,
    ) : IntoViewSight
}

internal fun isWaitableSightMiss(sight: IntoViewSight): Boolean =
    sight is IntoViewSight.Lost && isWaitableMiss(sight.error)

internal fun intoViewSightOf(
    windowRead: WindowRead,
    request: ScrollIntoViewRequest,
): IntoViewSight =
    when (windowRead) {
        is WindowRead.Windows -> {
            sightIn(windowRead, request.target)
        }

        is WindowRead.NoWindowMatches -> {
            val closestTitles = closestWindowTitles(windowRead.showingTitles, request.window)
            IntoViewSight.Lost(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))
        }
    }

private fun sightIn(
    windowRead: WindowRead.Windows,
    target: TapTarget,
): IntoViewSight =
    when (val choice = chooseTarget(windowRead.windows, target)) {
        is NodeChoice.Chosen -> sightOfNode(windowRead.windows, choice.node)
        NodeChoice.NoMatch -> IntoViewSight.Lost(missingTargetError(windowRead, target))
        is NodeChoice.Ambiguous -> IntoViewSight.Lost(AgentError.Ambiguous(choice.matches.map(::maskPasswords)))
        is NodeChoice.IndexOutOfRange -> IntoViewSight.Lost(outOfRangeError(choice))
    }

private fun chooseTarget(
    windows: List<WindowTree>,
    target: TapTarget,
): NodeChoice {
    val showing = chooseNode(findMatches(windows, target), indexOf(target))
    if (showing != NodeChoice.NoMatch) return showing
    return chooseScrolledOut(windows, target)
}

private fun sightOfNode(
    windows: List<WindowTree>,
    node: UiNode,
): IntoViewSight {
    val windowTree = windows.firstOrNull { window -> window.index == node.windowIndex } ?: return IntoViewSight.Stuck
    val pane = nearestClippingPane(windowTree, node) ?: return sightWithoutPane(node)
    val viewport = paneViewport(windowTree, pane) ?: return IntoViewSight.Stuck
    val direction = scrollDirectionToward(node.bounds, viewport) ?: return IntoViewSight.InView(node)
    return IntoViewSight.OutOfView(node, direction, PanePoint(windowTree.index, viewport.center))
}

private fun sightWithoutPane(node: UiNode): IntoViewSight {
    if (NodeState.SCROLLED_OUT in node.states) return IntoViewSight.Stuck
    return IntoViewSight.InView(node)
}

private fun missingTargetError(
    windowRead: WindowRead.Windows,
    target: TapTarget,
): AgentError {
    if (windowRead.isFocusBeingAnnounced) return AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE)
    if (!windowRead.isComplete) return AgentError.Timeout(PARTIAL_TREE_MESSAGE)
    return elementNotFound(closestIn(windowRead.windows, target), windowRead.windows)
}
