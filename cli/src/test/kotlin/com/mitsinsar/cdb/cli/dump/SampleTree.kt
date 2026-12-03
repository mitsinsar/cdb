package com.mitsinsar.cdb.cli.dump

import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun sampleNode(
    name: String? = "Settings",
    children: List<UiNode> = emptyList(),
): UiNode =
    UiNode(
        role = "push button",
        name = name,
        description = null,
        states = setOf(NodeState.ENABLED, NodeState.SHOWING),
        value = null,
        bounds = Bounds(x = 10.0, y = 20.0, width = 100.5, height = 40.0),
        testTag = null,
        windowIndex = 0,
        children = children,
    )

internal fun sampleTree(
    root: UiNode,
    hasTestTags: Boolean = true,
): CommandResult.TreeResult = CommandResult.TreeResult(listOf(WindowTree(0, "Main", root)), hasTestTags)
