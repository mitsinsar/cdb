package dev.cdb.protocol.tree

fun placedNodesOf(tree: WindowTree): List<PlacedNode> = placedUnder(tree.root, emptyList(), clip = null)

fun topmostFirst(placed: List<PlacedNode>): List<PlacedNode> =
    placed.sortedWith(compareByDescending<PlacedNode> { node -> node.path.size }.then(laterInTreeFirst))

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
    val own = PlacedNode(node, path, clip?.intersection(node.bounds) ?: node.bounds)
    val childClip = if (isScrollPaneRole(node.role)) own.visiblePart else clip
    return listOf(own) + node.children.flatMapIndexed { index, child -> placedUnder(child, path + index, childClip) }
}
