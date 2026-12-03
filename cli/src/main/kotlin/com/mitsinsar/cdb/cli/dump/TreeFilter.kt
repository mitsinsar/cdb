package com.mitsinsar.cdb.cli.dump

import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun filterTree(
    result: CommandResult.TreeResult,
    filter: String,
): CommandResult.TreeResult =
    result.copy(
        windows =
            result.windows.mapNotNull { window ->
                filterWindow(window, filter)
            },
    )

private fun filterWindow(
    window: WindowTree,
    filter: String,
): WindowTree? = pruned(window.root, filter)?.let { root -> window.copy(root = root) }

private fun pruned(
    node: UiNode,
    filter: String,
): UiNode? {
    val keptChildren = node.children.mapNotNull { child -> pruned(child, filter) }
    if (keptChildren.isEmpty() && !matches(node, filter)) return null
    return node.copy(children = keptChildren)
}

private fun matches(
    node: UiNode,
    filter: String,
): Boolean = ownTexts(node).any { text -> text.contains(filter, ignoreCase = true) }
