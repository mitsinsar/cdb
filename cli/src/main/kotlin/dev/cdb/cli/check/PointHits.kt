package dev.cdb.cli.check

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.PlacedNode
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import dev.cdb.protocol.tree.isWindowLevelRole
import dev.cdb.protocol.tree.layerAreasOf
import dev.cdb.protocol.tree.placedNodesOf
import dev.cdb.protocol.tree.topmostFirst

internal fun nodesAt(
    window: WindowTree,
    point: Point,
): List<UiNode> {
    val hits = placedNodesOf(window).filter { placed -> isHitAt(placed, point) }
    return topmostFirst(hits, layerAreasOf(window)).map { placed -> placed.node.copy(children = emptyList()) }
}

private fun isHitAt(
    placed: PlacedNode,
    point: Point,
): Boolean =
    NodeState.SHOWING in placed.node.states &&
        !isWindowLevelRole(placed.node.role) &&
        isInside(placed.visiblePart, point)

private fun isInside(
    bounds: Bounds,
    point: Point,
): Boolean {
    if (bounds.width <= 0 || bounds.height <= 0) return false
    return point.x in bounds.x..(bounds.x + bounds.width) && point.y in bounds.y..(bounds.y + bounds.height)
}
