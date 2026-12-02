package dev.cdb.protocol.request

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import kotlin.math.abs

const val FIRST_MARK_NUMBER = 1
const val MARK_BOUNDS_TOLERANCE = 1.0

data class MarkedElement(
    val role: String,
    val name: String?,
    val testTag: String?,
    val windowIndex: Int,
    val bounds: Bounds,
)

fun isMarkedElement(
    node: UiNode,
    element: MarkedElement,
): Boolean =
    node.role.equals(element.role, ignoreCase = true) &&
        node.name == element.name &&
        node.testTag == element.testTag &&
        node.windowIndex == element.windowIndex &&
        isSamePlace(node.bounds, element.bounds)

fun markedElementOf(node: UiNode): MarkedElement =
    MarkedElement(node.role, node.name, node.testTag, node.windowIndex, node.bounds)

fun isSamePlace(
    first: Bounds,
    second: Bounds,
): Boolean =
    isWithinTolerance(first.x, second.x) &&
        isWithinTolerance(first.y, second.y) &&
        isWithinTolerance(first.width, second.width) &&
        isWithinTolerance(first.height, second.height)

private fun isWithinTolerance(
    first: Double,
    second: Double,
): Boolean = abs(first - second) <= MARK_BOUNDS_TOLERANCE
