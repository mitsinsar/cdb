package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.markedElementOf
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode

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
