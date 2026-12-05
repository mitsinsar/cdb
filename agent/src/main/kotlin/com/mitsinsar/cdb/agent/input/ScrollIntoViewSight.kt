package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import com.mitsinsar.cdb.agent.tree.NodeChoice
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.ambiguousError
import com.mitsinsar.cdb.agent.tree.chooseNode
import com.mitsinsar.cdb.agent.tree.closestWindowTitles
import com.mitsinsar.cdb.agent.tree.findMatches
import com.mitsinsar.cdb.agent.tree.indexOf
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
        val pick: MatchPick,
    ) : IntoViewSight

    data class OutOfView(
        val node: UiNode,
        val direction: ScrollDirection,
        val panePoint: PanePoint,
        val pick: MatchPick,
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
            sightIn(windowRead, request)
        }

        is WindowRead.NoWindowMatches -> {
            val closestTitles = closestWindowTitles(windowRead.showingTitles, request.window)
            IntoViewSight.Lost(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))
        }
    }

private fun sightIn(
    windowRead: WindowRead.Windows,
    request: ScrollIntoViewRequest,
): IntoViewSight {
    val windows = windowRead.windows
    return when (val choice = chooseTarget(windows, PickedTarget(request.target, request.pick))) {
        is NodeChoice.Chosen -> sightOfNode(windows, choice.node, positionOf(windows, request.target, choice.node))
        NodeChoice.NoMatch -> IntoViewSight.Lost(missingTargetError(windowRead, request.target))
        is NodeChoice.Ambiguous -> IntoViewSight.Lost(ambiguousError(choice))
        is NodeChoice.IndexOutOfRange -> IntoViewSight.Lost(outOfRangeError(choice))
    }
}

private fun chooseTarget(
    windows: List<WindowTree>,
    picked: PickedTarget,
): NodeChoice =
    when (val pick = picked.pick) {
        MatchPick.ByIndex -> chooseByIndex(windows, picked.target)
        is MatchPick.AtPosition -> chooseAtPosition(windows, picked.target, pick.position)
    }

private fun chooseByIndex(
    windows: List<WindowTree>,
    target: TapTarget,
): NodeChoice {
    val showing = chooseNode(findMatches(windows, target), indexOf(target))
    if (showing != NodeChoice.NoMatch) return showing
    return chooseScrolledOut(windows, target)
}

private fun chooseAtPosition(
    windows: List<WindowTree>,
    target: TapTarget,
    position: Int,
): NodeChoice {
    val node = matchAtPosition(windows, target, position) ?: return NodeChoice.NoMatch
    return NodeChoice.Chosen(node)
}

private fun sightOfNode(
    windows: List<WindowTree>,
    node: UiNode,
    pick: MatchPick,
): IntoViewSight {
    val windowTree = windowHolding(windows, node) ?: return IntoViewSight.Stuck
    val pane = nearestClippingPane(windowTree, node) ?: return sightWithoutPane(node, pick)
    val viewport = paneViewport(windowTree, pane) ?: return IntoViewSight.Stuck
    val direction = scrollDirectionToward(node.bounds, viewport) ?: return IntoViewSight.InView(node, pick)
    return IntoViewSight.OutOfView(node, direction, PanePoint(windowTree.index, viewport.center), pick)
}

private fun sightWithoutPane(
    node: UiNode,
    pick: MatchPick,
): IntoViewSight {
    if (NodeState.SCROLLED_OUT in node.states) return IntoViewSight.Stuck
    return IntoViewSight.InView(node, pick)
}

private fun missingTargetError(
    windowRead: WindowRead.Windows,
    target: TapTarget,
): AgentError {
    if (windowRead.isFocusBeingAnnounced) return AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE)
    return missingElementError(windowRead, target)
}
