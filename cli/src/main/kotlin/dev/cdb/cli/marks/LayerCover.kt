package dev.cdb.cli.marks

import dev.cdb.protocol.request.isSamePlace
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.LayerArea
import dev.cdb.protocol.tree.Point

internal fun isCovered(
    box: Bounds,
    ownLayer: Int,
    areas: List<LayerArea>,
): Boolean = areas.any { layerArea -> layerArea.index > ownLayer && isSamePlace(box.intersection(layerArea.area), box) }

internal fun isPointCovered(
    point: Point,
    ownLayer: Int,
    areas: List<LayerArea>,
): Boolean = areas.any { layerArea -> layerArea.index > ownLayer && isInside(point, layerArea.area) }

private fun isInside(
    point: Point,
    area: Bounds,
): Boolean = point.x in area.x..(area.x + area.width) && point.y in area.y..(area.y + area.height)
