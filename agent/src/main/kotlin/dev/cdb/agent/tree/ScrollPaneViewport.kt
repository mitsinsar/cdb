package dev.cdb.agent.tree

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.clipInside
import dev.cdb.protocol.tree.isScrolledOut

// Compose marks lazy-list rows it laid out past the visible end showing, and a scrolling column marks every row
// showing; a row its scroll pane does not show cannot be seen or tapped, but the accessibility audit still reads it.
internal fun withRowsOutsideScrollPanesNotShowing(node: UiNode): UiNode = markedWithin(node, clip = null)

private fun markedWithin(
    node: UiNode,
    clip: Bounds?,
): UiNode {
    val childClip = clipInside(node, clip)
    return node.copy(
        states = statesWithin(node, clip),
        children = node.children.map { child -> markedWithin(child, childClip) },
    )
}

private fun statesWithin(
    node: UiNode,
    clip: Bounds?,
): Set<NodeState> {
    if (!isScrolledOut(node.bounds, clip)) return node.states
    return node.states - NodeState.SHOWING
}
