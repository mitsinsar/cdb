package dev.cdb.cli.marks

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.LayerArea
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.encloses

internal fun isCovered(
    box: Bounds,
    ownLayer: Int,
    areas: List<LayerArea>,
): Boolean = areas.any { layerArea -> layerArea.index > ownLayer && encloses(layerArea.area, box) }

internal fun isPointCovered(
    point: Point,
    ownLayer: Int,
    areas: List<LayerArea>,
): Boolean = areas.any { layerArea -> layerArea.index > ownLayer && point in layerArea.area }
