package com.mitsinsar.cdb.cli.dump

import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

private data class PlacedNode(
    val depth: Int,
    val node: UiNode,
)

private const val CUT_MARK = "…"

internal fun printCompactTree(
    result: CommandResult.TreeResult,
    options: CompactOptions,
): String {
    val filtered = options.filter?.let { filter -> filterTree(result, filter) } ?: result
    return filtered.windows.flatMap { window -> windowLines(window, options.maxDepth) }.joinToString("\n")
}

private fun windowLines(
    window: WindowTree,
    maxDepth: Int?,
): List<String> = listOf(windowHeader(window)) + linesOf(placeNodes(window.root, ROOT_DEPTH), maxDepth)

private fun placeNodes(
    node: UiNode,
    depth: Int,
): List<PlacedNode> {
    if (!isWorthShowing(node)) return emptyList()
    val shownChildren = node.children.filter(::isWorthShowing)
    if (!hasOwnText(node) && shownChildren.size == 1) return placeNodes(shownChildren.single(), depth)
    return listOf(PlacedNode(depth, node)) + shownChildren.flatMap { child -> placeNodes(child, depth + 1) }
}

private fun isWorthShowing(node: UiNode): Boolean = hasOwnText(node) || node.children.any(::isWorthShowing)

private fun hasOwnText(node: UiNode): Boolean = ownTexts(node).any { text -> text.isNotEmpty() }

private fun linesOf(
    placed: List<PlacedNode>,
    maxDepth: Int?,
): List<String> = if (maxDepth == null) placed.map(::lineOf) else linesWithCuts(placed, maxDepth)

private fun linesWithCuts(
    placed: List<PlacedNode>,
    maxDepth: Int,
): List<String> {
    val lines = mutableListOf<String>()
    var cutCount = 0

    fun flushCut() {
        if (cutCount > 0) lines.add(cutLine(maxDepth, cutCount))
        cutCount = 0
    }
    for (entry in placed) {
        if (entry.depth > maxDepth) {
            cutCount++
        } else {
            flushCut()
            lines.add(lineOf(entry))
        }
    }
    flushCut()
    return lines
}

private fun lineOf(placed: PlacedNode): String = INDENT.repeat(placed.depth) + nodeLine(placed.node)

private fun cutLine(
    maxDepth: Int,
    cutCount: Int,
): String = INDENT.repeat(maxDepth + 1) + "$CUT_MARK $cutCount more"
