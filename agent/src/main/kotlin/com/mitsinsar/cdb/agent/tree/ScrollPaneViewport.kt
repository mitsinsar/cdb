package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.clipInside
import com.mitsinsar.cdb.protocol.tree.isScrolledOut

// Compose marks lazy-list rows it laid out past the visible end showing, and a scrolling column marks every row
// showing; a row its scroll pane does not show cannot be seen or tapped, but the accessibility audit still reads it,
// so it is marked scrolled out. An element that was not showing anyway is hidden for another reason and keeps that.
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
    if (!isScrolledOut(node.bounds, clip) || NodeState.SHOWING !in node.states) return node.states
    return node.states - NodeState.SHOWING + NodeState.SCROLLED_OUT
}
