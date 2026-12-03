package dev.cdb.cli.marks

import dev.cdb.protocol.request.isSamePlace
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.LayerArea

internal fun isCovered(
    box: Bounds,
    ownLayer: Int,
    areas: List<LayerArea>,
): Boolean = areas.any { layerArea -> layerArea.index > ownLayer && isSamePlace(box.intersection(layerArea.area), box) }
