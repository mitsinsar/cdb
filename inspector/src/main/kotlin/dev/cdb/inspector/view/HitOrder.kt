package dev.cdb.inspector.view

import dev.cdb.protocol.tree.WindowTree
import dev.cdb.protocol.tree.layerAreasOf
import dev.cdb.protocol.tree.placedNodesOf
import dev.cdb.protocol.tree.topmostFirst

internal fun hitOrderOf(
    tree: WindowTree,
    rows: List<NodeRow>,
): List<Int> {
    val rowsByPath = rows.associateBy { row -> row.path }
    return topmostFirst(placedNodesOf(tree), layerAreasOf(tree))
        .mapNotNull { placed -> rowsByPath[pathText(placed.path)] }
        .filter { row -> row.isShowing && row.area != null }
        .map { row -> row.id }
}
