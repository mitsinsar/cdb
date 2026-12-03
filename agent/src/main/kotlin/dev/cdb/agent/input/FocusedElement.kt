package dev.cdb.agent.input

import dev.cdb.agent.tree.allNodes
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal fun isFocusedElement(
    windows: List<WindowTree>,
    target: UiNode,
): Boolean {
    val sameKind = allNodes(windows).filter { node -> isSameKind(node, target) }
    val onlyNamesake = sameKind.singleOrNull { node -> hasSameIdentity(node, target) }
    return sameKind.any { node -> NodeState.FOCUSED in node.states && isTarget(node, target, onlyNamesake) }
}

// A field can move a few points when it takes focus (a material AlertDialog re-lays out around it), and its name can
// gain a placeholder, so an element is told by bounds that overlap the clicked ones, or by a name and tag that no
// other element of its window and role shares.
private fun isTarget(
    node: UiNode,
    target: UiNode,
    onlyNamesake: UiNode?,
): Boolean = isInClickedPlace(node, target) || node === onlyNamesake

private fun isSameKind(
    node: UiNode,
    target: UiNode,
): Boolean = node.windowIndex == target.windowIndex && node.role == target.role

private fun isInClickedPlace(
    node: UiNode,
    target: UiNode,
): Boolean = node.bounds == target.bounds || hasArea(node.bounds.intersection(target.bounds))

private fun hasSameIdentity(
    node: UiNode,
    target: UiNode,
): Boolean {
    if (target.name == null && target.testTag == null) return false
    return node.name == target.name && node.testTag == target.testTag
}

private fun hasArea(bounds: Bounds): Boolean = bounds.width > 0 && bounds.height > 0
