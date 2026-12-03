package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.tree.Bounds

// AWT rounds an element's location and size to whole points separately, so an edge can be one point past its container.
private const val ROUNDING_POINTS = 1.0

fun isInside(
    inner: Bounds,
    outer: Bounds,
): Boolean =
    inner.x >= outer.x - ROUNDING_POINTS &&
        inner.y >= outer.y - ROUNDING_POINTS &&
        inner.x + inner.width <= outer.x + outer.width + ROUNDING_POINTS &&
        inner.y + inner.height <= outer.y + outer.height + ROUNDING_POINTS
