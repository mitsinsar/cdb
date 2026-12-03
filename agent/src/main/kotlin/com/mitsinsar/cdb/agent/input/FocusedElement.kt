package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.allNodes
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun isFocusedElement(
    windows: List<WindowTree>,
    target: UiNode,
): Boolean {
    val sameKind = allNodes(windows).filter { node -> isSameKind(node, target) }
    val onlyNamesake = sameKind.singleOrNull { node -> hasSameIdentity(node, target) }
    return sameKind.any { node -> NodeState.FOCUSED in node.states && isTarget(node, target, onlyNamesake) }
}

// A field can move a few points when it takes focus (a material AlertDialog re-lays out around it), and its name can
// gain a placeholder, so an element is told by bounds that hold the clicked element's centre, where the click went,
// or by a name and tag that no other element of its window and role shares.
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
): Boolean = target.bounds.center in node.bounds

private fun hasSameIdentity(
    node: UiNode,
    target: UiNode,
): Boolean {
    if (target.name == null && target.testTag == null) return false
    return node.name == target.name && node.testTag == target.testTag
}
