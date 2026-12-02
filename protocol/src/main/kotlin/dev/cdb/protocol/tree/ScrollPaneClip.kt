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
