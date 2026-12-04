package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun menuBarPathTo(
    windows: List<WindowTree>,
    item: UiNode,
): List<String> {
    val chain = windows.firstNotNullOfOrNull { window -> chainTo(window.root, item) }.orEmpty()
    return chain.filter { node -> NodeState.IN_MENU_BAR in node.states }.mapNotNull { node -> node.name }
}

private fun chainTo(
    node: UiNode,
    item: UiNode,
): List<UiNode>? {
    if (node === item) return listOf(node)
    val chainBelow = node.children.firstNotNullOfOrNull { child -> chainTo(child, item) } ?: return null
    return listOf(node) + chainBelow
}
