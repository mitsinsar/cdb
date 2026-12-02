package dev.cdb.cli.marks

import dev.cdb.protocol.request.MarkedElement
import dev.cdb.protocol.request.markedElementOf
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode

internal data class NumberedNode(
    val number: Int,
    val node: UiNode,
    val visibleBox: Bounds,
) {
    val element: MarkedElement
        get() = markedElementOf(node)
}

internal data class Mark(
    val number: Int,
    val element: MarkedElement,
)

internal data class MarkSet(
    val window: Int,
    val marks: List<Mark>,
)
