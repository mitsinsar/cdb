package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.PlacedNode
import com.mitsinsar.cdb.protocol.tree.Point
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.hasArea
import com.mitsinsar.cdb.protocol.tree.isWindowLevelRole
import com.mitsinsar.cdb.protocol.tree.layerAreasOf
import com.mitsinsar.cdb.protocol.tree.placedNodesOf
import com.mitsinsar.cdb.protocol.tree.topmostFirst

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
        hasArea(placed.visiblePart) &&
        point in placed.visiblePart
