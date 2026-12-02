package dev.cdb.inspector

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode

data class NodeWording(
    val line: (UiNode) -> String,
    val bounds: (Bounds) -> String,
)
