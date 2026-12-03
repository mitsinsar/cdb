package com.mitsinsar.cdb.protocol.tree

data class PlacedNode(
    val node: UiNode,
    val path: List<Int>,
    val visiblePart: Bounds,
)
