package dev.cdb.agent.tree

import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal fun findMatches(
    windows: List<WindowTree>,
    target: TapTarget,
): List<UiNode> = matchesAmong(allNodes(windows), target)

internal fun findMatchesUnder(
    root: UiNode,
    target: TapTarget,
): List<UiNode> = matchesAmong(flatten(root), target)

internal fun allNodes(windows: List<WindowTree>): List<UiNode> = windows.flatMap { window -> flatten(window.root) }

internal fun flatten(node: UiNode): List<UiNode> = listOf(node) + node.children.flatMap(::flatten)

private fun matchesAmong(
    nodes: List<UiNode>,
    target: TapTarget,
): List<UiNode> =
    when (target) {
        is TapTarget.ByText -> nodes.filter { node -> hasText(node, target) }
        is TapTarget.ByTag -> nodes.filter { node -> node.testTag == target.tag }
        is TapTarget.ByRole -> emptyList()
        is TapTarget.At -> emptyList()
    }

private fun hasText(
    node: UiNode,
    target: TapTarget.ByText,
): Boolean {
    val name = node.name ?: return false
    return when (target.match) {
        TextMatch.EXACT -> name == target.text
        TextMatch.CONTAINS -> name.contains(target.text)
        TextMatch.REGEX -> false
    }
}
