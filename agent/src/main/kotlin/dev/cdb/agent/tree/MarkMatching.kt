package dev.cdb.agent.tree

import dev.cdb.protocol.request.MarkedElement
import dev.cdb.protocol.request.isSamePlace
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal fun isMarkedElement(
    node: UiNode,
    element: MarkedElement,
): Boolean =
    node.role.equals(element.role, ignoreCase = true) &&
        node.name == element.name &&
        node.testTag == element.testTag &&
        node.windowIndex == element.windowIndex &&
        isSamePlace(node.bounds, element.bounds)

internal fun namesAtMark(
    windows: List<WindowTree>,
    element: MarkedElement,
): List<String> {
    val centre = element.bounds.center
    return windows
        .filter { window -> window.index == element.windowIndex }
        .flatMap { window -> flatten(window.root) }
        .filter { node -> contains(node.bounds, centre) }
        .reversed()
        .map { node -> node.name ?: node.role }
        .distinct()
        .take(CLOSEST_LIMIT)
}

private fun contains(
    bounds: Bounds,
    point: Point,
): Boolean = point.x in bounds.x..(bounds.x + bounds.width) && point.y in bounds.y..(bounds.y + bounds.height)
