package dev.cdb.agent.tree

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.clipInside
import dev.cdb.protocol.tree.isScrolledOut

// Compose keeps lazy-list rows it laid out past the visible end in the accessibility tree, marked showing,
// and a scrolling column keeps every row; a row its scroll pane does not show cannot be read or tapped.
internal fun withoutRowsOutsideScrollPanes(node: UiNode): UiNode = keptWithin(node, clip = null)

private fun keptWithin(
    node: UiNode,
    clip: Bounds?,
): UiNode {
    val childClip = clipInside(node, clip)
    val placed = node.children.filterNot { child -> isScrolledOut(child.bounds, childClip) }
    return node.copy(children = placed.map { child -> keptWithin(child, childClip) })
}
