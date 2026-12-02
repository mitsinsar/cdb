package dev.cdb.agent.tree

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.isScrollPaneRole

// Compose keeps lazy-list rows it laid out past the visible end in the accessibility tree, marked showing,
// and a scrolling column keeps every row; a row its scroll pane does not show cannot be read or tapped.
internal fun withoutRowsOutsideScrollPanes(node: UiNode): UiNode = keptWithin(node, viewport = null)

private fun keptWithin(
    node: UiNode,
    viewport: Bounds?,
): UiNode {
    val childViewport = if (isScrollPaneRole(node.role)) node.bounds else viewport
    val placed = node.children.filter { child -> isPlacedIn(child.bounds, childViewport) }
    return node.copy(children = placed.map { child -> keptWithin(child, childViewport) })
}

private fun isPlacedIn(
    bounds: Bounds,
    viewport: Bounds?,
): Boolean {
    if (viewport == null || bounds.width <= 0 || bounds.height <= 0) return true
    val shown = bounds.intersection(viewport)
    return shown.width > 0 && shown.height > 0
}
