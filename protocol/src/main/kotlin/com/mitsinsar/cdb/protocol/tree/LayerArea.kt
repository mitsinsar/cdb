package com.mitsinsar.cdb.protocol.tree

import kotlin.math.max
import kotlin.math.min

data class LayerArea(
    val index: Int,
    val area: Bounds,
)

fun layerAreasOf(window: WindowTree): List<LayerArea> =
    placedNodesOf(window)
        .mapNotNull(::showingLayerPartOf)
        .groupBy({ (layer, _) -> layer }, { (_, part) -> part })
        .mapNotNull { (layer, parts) -> layerAreaOf(layer, parts, window.root.bounds) }

private fun showingLayerPartOf(placed: PlacedNode): Pair<NodeLayer, Bounds>? {
    if (NodeState.SHOWING !in placed.node.states) return null
    return placed.node.layer?.let { layer -> layer to placed.visiblePart }
}

private fun layerAreaOf(
    layer: NodeLayer,
    parts: List<Bounds>,
    windowBounds: Bounds,
): LayerArea? = areaOf(layer.kind, parts, windowBounds)?.let { area -> LayerArea(layer.index, area) }

// An in-window dialog is modal: a click beside it reaches its scrim, not what is drawn there. A popup's first
// element is its root, whose bounds can span the window, so the popup covers the visible parts of its other
// elements. An element whose bounds could not be read has no size and covers nothing.
private fun areaOf(
    kind: LayerKind,
    parts: List<Bounds>,
    windowBounds: Bounds,
): Bounds? {
    if (kind == LayerKind.DIALOG) return windowBounds
    val shownParts = parts.drop(1).filter(::hasArea).ifEmpty { parts.take(1).filter(::hasArea) }
    return shownParts.reduceOrNull(::union)
}

private fun union(
    first: Bounds,
    second: Bounds,
): Bounds {
    val left = min(first.x, second.x)
    val top = min(first.y, second.y)
    val right = max(first.x + first.width, second.x + second.width)
    val bottom = max(first.y + first.height, second.y + second.height)
    return Bounds(left, top, right - left, bottom - top)
}

// An area's right and bottom edges are stored as a width and height, which need not add back exactly to the edge
// they came from at a fractional scale, so containment allows the marks' tolerance.
fun encloses(
    area: Bounds,
    part: Bounds,
): Boolean = isSamePlace(part.intersection(area), part)
