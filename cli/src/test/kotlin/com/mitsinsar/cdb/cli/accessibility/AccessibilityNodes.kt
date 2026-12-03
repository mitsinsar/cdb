package com.mitsinsar.cdb.cli.accessibility

import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal val unlabelledButton = auditedNode("push button", Bounds(0.0, 193.0, 40.0, 40.0))

internal val unnamedLogo = auditedNode("unknown", Bounds(0.0, 169.0, 24.0, 24.0)).copy(testTag = "logo")

internal val namedButton = auditedNode("push button", Bounds(10.0, 20.0, 80.0, 30.0)).copy(name = "Increment")

internal fun auditedNode(
    role: String,
    bounds: Bounds,
): UiNode =
    UiNode(
        role = role,
        name = null,
        description = null,
        states = setOf(NodeState.ENABLED, NodeState.SHOWING),
        value = null,
        bounds = bounds,
        testTag = null,
        windowIndex = 0,
        children = emptyList(),
    )

internal fun auditedWindow(
    index: Int,
    title: String,
    vararg children: UiNode,
): WindowTree {
    val root = auditedNode("frame", Bounds(0.0, 0.0, 900.0, 400.0)).copy(name = title, children = children.toList())
    return WindowTree(index, title, root)
}

internal fun auditedTree(vararg windows: WindowTree): CommandResult.TreeResult =
    CommandResult.TreeResult(windows.toList(), hasTestTags = true)
