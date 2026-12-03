package com.mitsinsar.cdb.protocol.tree

private const val BENEATH_CONTENT = WINDOW_CONTENT_LAYER - 1

fun placedNodesOf(tree: WindowTree): List<PlacedNode> = placedUnder(tree.root, emptyList(), clip = null)

fun topmostFirst(
    placed: List<PlacedNode>,
    areas: List<LayerArea>,
): List<PlacedNode> =
    placed.sortedWith(
        compareByDescending<PlacedNode> { placed -> clickLayerOf(placed, areas) }
            .thenByDescending { placed -> placed.path.size }
            .then(laterInTreeFirst),
    )

// A popup's root can span the window while the popup draws only a menu or a tooltip, so a layered node outside the
// area its layer covers (the area the marks use) draws nothing there, and ranks beneath the window's content.
private fun clickLayerOf(
    placed: PlacedNode,
    areas: List<LayerArea>,
): Int {
    val layer = placed.node.layer ?: return WINDOW_CONTENT_LAYER
    val layerArea = areas.firstOrNull { area -> area.index == layer.index } ?: return BENEATH_CONTENT
    if (!encloses(layerArea.area, placed.visiblePart)) return BENEATH_CONTENT
    return layer.index
}

private val laterInTreeFirst = Comparator<PlacedNode> { first, second -> comparePaths(second.path, first.path) }

private fun comparePaths(
    first: List<Int>,
    second: List<Int>,
): Int {
    val firstDifference = first.zip(second).firstOrNull { (left, right) -> left != right }
    return firstDifference?.let { (left, right) -> left.compareTo(right) } ?: first.size.compareTo(second.size)
}

private fun placedUnder(
    node: UiNode,
    path: List<Int>,
    clip: Bounds?,
): List<PlacedNode> {
    val own = PlacedNode(node, path, shownPart(node.bounds, clip))
    val childClip = clipInside(node, clip)
    return listOf(own) + node.children.flatMapIndexed { index, child -> placedUnder(child, path + index, childClip) }
}
