package dev.cdb.agent.input

import dev.cdb.agent.tree.allNodes
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal fun isFocusedElement(
    windows: List<WindowTree>,
    target: UiNode,
): Boolean = allNodes(windows).any { node -> NodeState.FOCUSED in node.states && isSameElement(node, target) }

// A field can move a few points when it takes focus (a material AlertDialog re-lays out around it), and its name can
// gain a placeholder, so an element is told by its bounds or by its name or tag.
private fun isSameElement(
    node: UiNode,
    target: UiNode,
): Boolean {
    if (node.windowIndex != target.windowIndex || node.role != target.role) return false
    return node.bounds == target.bounds || hasSameIdentity(node, target)
}

private fun hasSameIdentity(
    node: UiNode,
    target: UiNode,
): Boolean {
    if (target.name == null && target.testTag == null) return false
    return node.name == target.name && node.testTag == target.testTag
}
