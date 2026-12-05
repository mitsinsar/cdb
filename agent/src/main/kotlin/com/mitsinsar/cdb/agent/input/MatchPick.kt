package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.NodeChoice
import com.mitsinsar.cdb.agent.tree.allNodes
import com.mitsinsar.cdb.agent.tree.chooseNode
import com.mitsinsar.cdb.agent.tree.findMatches
import com.mitsinsar.cdb.agent.tree.indexOf
import com.mitsinsar.cdb.agent.tree.matchesAmong
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

// Scrolling changes which matches are showing, so a target's index among them drifts with every step. Once found, a
// target being scrolled into view is held by its position among all matches, showing or scrolled out, in tree order.
internal sealed interface MatchPick {
    data object ByIndex : MatchPick

    data class AtPosition(
        val position: Int,
    ) : MatchPick
}

internal data class PickedTarget(
    val target: TapTarget,
    val pick: MatchPick = MatchPick.ByIndex,
)

internal fun chooseShowing(
    windows: List<WindowTree>,
    picked: PickedTarget,
): NodeChoice =
    when (val pick = picked.pick) {
        MatchPick.ByIndex -> chooseNode(findMatches(windows, picked.target), indexOf(picked.target))
        is MatchPick.AtPosition -> chooseShowingAtPosition(windows, picked.target, pick.position)
    }

private fun chooseShowingAtPosition(
    windows: List<WindowTree>,
    target: TapTarget,
    position: Int,
): NodeChoice {
    val node = matchAtPosition(windows, target, position) ?: return NodeChoice.NoMatch
    if (NodeState.SHOWING !in node.states) return NodeChoice.NoMatch
    return NodeChoice.Chosen(node)
}

internal fun matchAtPosition(
    windows: List<WindowTree>,
    target: TapTarget,
    position: Int,
): UiNode? = reachableMatches(windows, target).getOrNull(position)

internal fun positionOf(
    windows: List<WindowTree>,
    target: TapTarget,
    node: UiNode,
): MatchPick.AtPosition =
    MatchPick.AtPosition(
        reachableMatches(windows, target).indexOfFirst { match ->
            match === node
        },
    )

private fun reachableMatches(
    windows: List<WindowTree>,
    target: TapTarget,
): List<UiNode> = matchesAmong(allNodes(windows).filter(::isShowingOrScrolledOut), target)

private fun isShowingOrScrolledOut(node: UiNode): Boolean =
    NodeState.SHOWING in node.states || NodeState.SCROLLED_OUT in node.states
