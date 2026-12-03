package com.mitsinsar.cdb.inspector

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.UiNode

data class NodeWording(
    val line: (UiNode) -> String,
    val bounds: (Bounds) -> String,
    val layer: (NodeLayer) -> String,
)
