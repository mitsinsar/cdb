package com.mitsinsar.cdb.inspector

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.UiNode

val sampleWording =
    NodeWording(
        line = { node: UiNode -> listOfNotNull(node.role, node.name).joinToString(" ") },
        bounds = { bounds: Bounds -> "${bounds.x},${bounds.y} ${bounds.width}x${bounds.height}" },
        layer = { layer: NodeLayer -> "${layer.kind} ${layer.index}" },
    )
