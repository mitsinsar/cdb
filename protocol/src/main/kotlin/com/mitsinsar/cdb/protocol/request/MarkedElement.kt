package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.isSamePlace

const val FIRST_MARK_NUMBER = 1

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
