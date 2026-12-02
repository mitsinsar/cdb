package dev.cdb.agent.input

import dev.cdb.agent.tree.allNodes
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal fun isFocusedElement(
    windows: List<WindowTree>,
    target: UiNode,
): Boolean = allNodes(windows).any { node -> NodeState.FOCUSED in node.states && isSameElement(node, target) }

// A field can move a few points when it takes focus (a material AlertDialog re-lays out around it), so an element
// is told by its name or tag, and by its bounds only when it has neither.
private fun isSameElement(
    node: UiNode,
    target: UiNode,
): Boolean {
    if (node.windowIndex != target.windowIndex || node.role != target.role) return false
    if (target.name == null && target.testTag == null) return node.bounds == target.bounds
    return node.name == target.name && node.testTag == target.testTag
}
