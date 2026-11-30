package dev.cdb.agent.tree

import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal fun findMatches(
    windows: List<WindowTree>,
    target: TapTarget,
): List<UiNode> =
    when (target) {
        is TapTarget.ByText -> allNodes(windows).filter { node -> hasText(node, target) }
        is TapTarget.ByTag -> allNodes(windows).filter { node -> node.testTag == target.tag }
        is TapTarget.At -> emptyList()
    }

internal fun allNodes(windows: List<WindowTree>): List<UiNode> = windows.flatMap { window -> flatten(window.root) }

internal fun flatten(node: UiNode): List<UiNode> = listOf(node) + node.children.flatMap(::flatten)

private fun hasText(
    node: UiNode,
    target: TapTarget.ByText,
): Boolean {
    val name = node.name ?: return false
    return when (target.match) {
        TextMatch.EXACT -> name == target.text
        TextMatch.CONTAINS -> name.contains(target.text)
    }
}
