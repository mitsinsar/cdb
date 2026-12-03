package com.mitsinsar.cdb.protocol.tree

data class UiNode(
    val role: String,
    val name: String?,
    val description: String?,
    val states: Set<NodeState>,
    val value: String?,
    val bounds: Bounds,
    val testTag: String?,
    val windowIndex: Int,
    val children: List<UiNode>,
    val layer: NodeLayer? = null,
)
