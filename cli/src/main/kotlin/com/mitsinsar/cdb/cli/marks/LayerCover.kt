package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerArea
import com.mitsinsar.cdb.protocol.tree.Point
import com.mitsinsar.cdb.protocol.tree.encloses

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
