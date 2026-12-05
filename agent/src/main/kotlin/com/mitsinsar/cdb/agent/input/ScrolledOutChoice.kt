package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.NodeChoice
import com.mitsinsar.cdb.agent.tree.allNodes
import com.mitsinsar.cdb.agent.tree.chooseNode
import com.mitsinsar.cdb.agent.tree.indexOf
import com.mitsinsar.cdb.agent.tree.matchesAmong
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

// A mark is matched by its bounds, which scrolling moves, so it could not be found again after a step.
internal fun canScrollTo(target: TapTarget): Boolean = target !is TapTarget.ByMark

internal fun hasScrolledOutTarget(
    windows: List<WindowTree>,
    target: TapTarget,
): Boolean {
    if (!canScrollTo(target)) return false
    return when (val choice = chooseScrolledOut(windows, target)) {
        is NodeChoice.Chosen -> isInClippingPane(windows, choice.node)
        is NodeChoice.Ambiguous -> choice.matches.any { node -> isInClippingPane(windows, node) }
        NodeChoice.NoMatch, is NodeChoice.IndexOutOfRange -> false
    }
}

private fun isInClippingPane(
    windows: List<WindowTree>,
    node: UiNode,
): Boolean {
    val windowTree = windowHolding(windows, node) ?: return false
    return nearestClippingPane(windowTree, node) != null
}

internal fun windowHolding(
    windows: List<WindowTree>,
    node: UiNode,
): WindowTree? = windows.firstOrNull { window -> window.index == node.windowIndex }

internal fun chooseScrolledOut(
    windows: List<WindowTree>,
    target: TapTarget,
): NodeChoice = chooseNode(scrolledOutMatches(windows, target), indexOf(target))

internal fun countScrolledOutMatches(
    windows: List<WindowTree>,
    target: TapTarget,
): Int {
    if (!canScrollTo(target)) return 0
    return scrolledOutMatches(windows, target).count { node -> isInClippingPane(windows, node) }
}

private fun scrolledOutMatches(
    windows: List<WindowTree>,
    target: TapTarget,
): List<UiNode> {
    val scrolledOutNodes = allNodes(windows).filter { node -> NodeState.SCROLLED_OUT in node.states }
    return matchesAmong(scrolledOutNodes, target)
}
