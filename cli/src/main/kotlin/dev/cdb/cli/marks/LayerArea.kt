package dev.cdb.cli.marks

import dev.cdb.protocol.request.isSamePlace
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.LayerKind
import dev.cdb.protocol.tree.NodeLayer
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import kotlin.math.max
import kotlin.math.min

internal data class LayerArea(
    val index: Int,
    val area: Bounds,
)

internal fun layerAreasOf(window: WindowTree): List<LayerArea> =
    showingLayerNodesUnder(window.root)
        .groupBy({ (layer, _) -> layer }, { (_, node) -> node })
        .map { (layer, nodes) -> LayerArea(layer.index, areaOf(layer.kind, nodes, window.root.bounds)) }

internal fun isCovered(
    box: Bounds,
    ownLayer: Int,
    areas: List<LayerArea>,
): Boolean = areas.any { layerArea -> layerArea.index > ownLayer && isSamePlace(box.intersection(layerArea.area), box) }

private fun showingLayerNodesUnder(node: UiNode): List<Pair<NodeLayer, UiNode>> {
    val own = node.layer?.takeIf { NodeState.SHOWING in node.states }?.let { layer -> layer to node }
    return listOfNotNull(own) + node.children.flatMap(::showingLayerNodesUnder)
}

// An in-window dialog is modal: a click beside it reaches its scrim, not what is drawn there. A popup's first
// element is its root, whose bounds can span the window, so the popup covers what its other elements span.
private fun areaOf(
    kind: LayerKind,
    nodes: List<UiNode>,
    windowBounds: Bounds,
): Bounds {
    if (kind == LayerKind.DIALOG) return windowBounds
    val elements = nodes.drop(1).ifEmpty { nodes }
    return elements.map(UiNode::bounds).reduce(::union)
}

private fun union(
    first: Bounds,
    second: Bounds,
): Bounds {
    val left = min(first.x, second.x)
    val top = min(first.y, second.y)
    val right = max(first.x + first.width, second.x + second.width)
    val bottom = max(first.y + first.height, second.y + second.height)
    return Bounds(left, top, right - left, bottom - top)
}
