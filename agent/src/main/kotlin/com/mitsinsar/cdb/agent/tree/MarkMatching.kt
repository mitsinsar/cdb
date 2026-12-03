package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun namesAtMark(
    windows: List<WindowTree>,
    element: MarkedElement,
): List<String> {
    val centre = element.bounds.center
    return windows
        .filter { window -> window.index == element.windowIndex }
        .flatMap { window -> flatten(window.root) }
        .filter { node -> centre in node.bounds }
        .reversed()
        .map { node -> node.name ?: node.role }
        .distinct()
        .take(CLOSEST_LIMIT)
}
