package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.Point
import com.mitsinsar.cdb.protocol.tree.UiNode

// AWT reports an element's location and size as whole points, each rounded on its own, so an edge can be one point
// past the container that holds it.
private const val ROUNDING_POINTS = 1.0

internal fun isShown(
    node: UiNode,
    viewport: Bounds,
): Boolean {
    val bounds = node.bounds
    val isLargerThanViewport = bounds.width > viewport.width || bounds.height > viewport.height
    if (isLargerThanViewport) return contains(viewport, bounds.center)
    return contains(viewport, bounds)
}

private fun contains(
    outer: Bounds,
    point: Point,
): Boolean = point.x in outer.x..right(outer) && point.y in outer.y..bottom(outer)

private fun contains(
    outer: Bounds,
    inner: Bounds,
): Boolean {
    val isAfterStart = inner.x >= outer.x - ROUNDING_POINTS && inner.y >= outer.y - ROUNDING_POINTS
    val isBeforeEnd = right(inner) <= right(outer) + ROUNDING_POINTS && bottom(inner) <= bottom(outer) + ROUNDING_POINTS
    return isAfterStart && isBeforeEnd
}

private fun right(bounds: Bounds): Double = bounds.x + bounds.width

private fun bottom(bounds: Bounds): Double = bounds.y + bounds.height
