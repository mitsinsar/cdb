package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.UiNode

// Compose 1.5.12 lists a scene's owners to accessibility in reverse (ComposeBridge passes
// owners.asReversedMutable()), so its popups come before the window's content; 1.6 and newer list them in the order
// they are drawn. The content root (the first child outside any layer that has children of its own) is always drawn
// first, so layers listed before it are numbered from the last.
internal fun inDrawingOrder(root: UiNode): UiNode {
    val drawnIndices = layerStartsInDrawingOrder(root, outerIndex = null)
    val numbers = drawnIndices.withIndex().associate { (position, walkedIndex) -> walkedIndex to position + 1 }
    return renumbered(root, numbers)
}

private fun layerStartsInDrawingOrder(
    node: UiNode,
    outerIndex: Int?,
): List<Int> {
    val ownIndex = node.layer?.index
    val childStarts = node.children.map { child -> layerStartsInDrawingOrder(child, ownIndex) }
    val ordered = if (isListedTopmostFirst(node.children, childStarts)) childStarts.asReversed() else childStarts
    val ownStart = listOfNotNull(ownIndex.takeIf { ownIndex != outerIndex })
    return ownStart + ordered.flatten()
}

private fun isListedTopmostFirst(
    children: List<UiNode>,
    childStarts: List<List<Int>>,
): Boolean {
    val firstLayered = childStarts.indexOfFirst { starts -> starts.isNotEmpty() }
    if (firstLayered < 0) return false
    val contentRoot =
        children.indices.firstOrNull { index ->
            childStarts[index].isEmpty() &&
                children[index].children.isNotEmpty()
        }
    return contentRoot != null && contentRoot > firstLayered
}

private fun renumbered(
    node: UiNode,
    numbers: Map<Int, Int>,
): UiNode {
    val layer = node.layer?.let { walked -> walked.copy(index = numbers.getValue(walked.index)) }
    return node.copy(layer = layer, children = node.children.map { child -> renumbered(child, numbers) })
}
