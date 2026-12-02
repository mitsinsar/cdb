package dev.cdb.protocol.tree

fun clipInside(
    node: UiNode,
    clip: Bounds?,
): Bounds? {
    if (!isScrollPaneRole(node.role)) return clip
    return clip?.intersection(node.bounds) ?: node.bounds
}

fun shownPart(
    bounds: Bounds,
    clip: Bounds?,
): Bounds = clip?.let(bounds::intersection) ?: bounds

fun isScrolledOut(
    bounds: Bounds,
    clip: Bounds?,
): Boolean = clip != null && hasArea(bounds) && !hasArea(bounds.intersection(clip))

private fun hasArea(bounds: Bounds): Boolean = bounds.width > 0 && bounds.height > 0
