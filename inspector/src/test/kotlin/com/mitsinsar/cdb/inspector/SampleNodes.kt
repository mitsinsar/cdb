package com.mitsinsar.cdb.inspector

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

val sampleBounds = Bounds(x = 10.0, y = 20.0, width = 40.0, height = 30.0)

val showingStates: Set<NodeState> = setOf(NodeState.ENABLED, NodeState.SHOWING)

fun sampleNode(
    role: String,
    name: String? = null,
    children: List<UiNode> = emptyList(),
): UiNode =
    UiNode(
        role = role,
        name = name,
        description = null,
        states = showingStates,
        value = null,
        bounds = sampleBounds,
        testTag = null,
        windowIndex = 0,
        children = children,
    )

fun sampleWindow(vararg children: UiNode): WindowTree =
    WindowTree(index = 0, title = "Sample", root = sampleNode("frame", name = "Sample", children = children.toList()))
