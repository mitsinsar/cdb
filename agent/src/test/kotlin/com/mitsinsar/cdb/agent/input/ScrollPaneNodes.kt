package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.SCROLL_PANE_ROLE
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun scrollPane(
    bounds: Bounds,
    vararg children: UiNode,
): UiNode = namedNode("Pane", children.toList(), role = SCROLL_PANE_ROLE).withBounds(bounds)

internal fun UiNode.withBounds(bounds: Bounds): UiNode = copy(bounds = bounds)
