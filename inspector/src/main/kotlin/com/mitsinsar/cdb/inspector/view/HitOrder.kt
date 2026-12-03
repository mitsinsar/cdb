package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.layerAreasOf
import com.mitsinsar.cdb.protocol.tree.placedNodesOf
import com.mitsinsar.cdb.protocol.tree.topmostFirst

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
