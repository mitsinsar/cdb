package dev.cdb.inspector.view

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import dev.cdb.protocol.tree.isScrollPaneRole

internal data class PlacedNode(
    val node: UiNode,
    val path: List<Int>,
    val visiblePart: Bounds,
)

internal fun placedNodesOf(tree: WindowTree): List<PlacedNode> = placedUnder(tree.root, emptyList(), clip = null)

internal fun pathText(path: List<Int>): String = path.joinToString(".")

private fun placedUnder(
    node: UiNode,
    path: List<Int>,
    clip: Bounds?,
): List<PlacedNode> {
    val own = PlacedNode(node, path, clip?.intersection(node.bounds) ?: node.bounds)
    val childClip = if (isScrollPaneRole(node.role)) own.visiblePart else clip
    return listOf(own) + node.children.flatMapIndexed { index, child -> placedUnder(child, path + index, childClip) }
}
