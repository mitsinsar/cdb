package com.mitsinsar.cdb.protocol.tree

private val NOTHING_SHOWN = Bounds(x = 0.0, y = 0.0, width = 0.0, height = 0.0)

// A scroll pane whose bounds could not be read has no size, and must not hide everything in it.
fun clipInside(
    node: UiNode,
    clip: Bounds?,
): Bounds? {
    if (isScrolledOut(node.bounds, clip)) return NOTHING_SHOWN
    if (!isScrollPaneRole(node.role) || !hasArea(node.bounds)) return clip
    return clip?.intersection(node.bounds) ?: node.bounds
}

fun shownPart(
    bounds: Bounds,
    clip: Bounds?,
): Bounds = clip?.let(bounds::intersection) ?: bounds

fun isScrolledOut(
    bounds: Bounds,
    clip: Bounds?,
): Boolean {
    if (clip == null) return false
    if (!hasArea(clip)) return true
    return hasArea(bounds) && !hasArea(bounds.intersection(clip))
}

fun hasArea(bounds: Bounds): Boolean = bounds.width > 0 && bounds.height > 0
