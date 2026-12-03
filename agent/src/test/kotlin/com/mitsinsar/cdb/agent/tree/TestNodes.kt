package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun namedNode(
    name: String?,
    children: List<UiNode> = emptyList(),
    role: String = "push button",
): UiNode =
    UiNode(
        role = role,
        name = name,
        description = null,
        states = setOf(NodeState.ENABLED, NodeState.SHOWING),
        value = null,
        bounds = Bounds(x = 0.0, y = 0.0, width = 10.0, height = 10.0),
        testTag = null,
        windowIndex = 0,
        children = children,
    )

internal fun windowOf(vararg nodes: UiNode): WindowTree =
    WindowTree(index = 0, title = "window", root = namedNode(name = null, children = nodes.toList()))

internal fun notShowing(node: UiNode): UiNode = node.copy(states = node.states - NodeState.SHOWING)
