package dev.cdb.agent.input

import dev.cdb.agent.tree.allNodes
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal fun isFocusedElement(
    windows: List<WindowTree>,
    target: UiNode,
): Boolean =
    allNodes(windows).any { node ->
        NodeState.FOCUSED in node.states && node.role == target.role && node.bounds == target.bounds
    }
