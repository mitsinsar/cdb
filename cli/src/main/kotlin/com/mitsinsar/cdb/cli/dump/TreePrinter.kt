package com.mitsinsar.cdb.cli.dump

import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal const val INDENT = "  "
internal const val ROOT_DEPTH = 1

internal fun printTree(result: CommandResult.TreeResult): String =
    buildList { result.windows.forEach { window -> addWindow(window) } }.joinToString("\n")

private fun MutableList<String>.addWindow(window: WindowTree) {
    add(windowHeader(window))
    addNode(window.root, ROOT_DEPTH)
}

private fun MutableList<String>.addNode(
    node: UiNode,
    depth: Int,
) {
    add(INDENT.repeat(depth) + nodeLine(node))
    node.children.forEach { child -> addNode(child, depth + 1) }
}
