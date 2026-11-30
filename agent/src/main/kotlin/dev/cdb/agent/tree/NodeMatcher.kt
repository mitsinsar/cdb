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
        is TapTarget.ByText -> {
            val hasText = textMatcherOf(target)
            nodes.filter { node -> hasText(node) && hasRole(node, target.role) }
        }

        is TapTarget.ByTag -> {
            nodes.filter { node -> node.testTag == target.tag && hasRole(node, target.role) }
        }

        is TapTarget.ByRole -> {
            nodes.filter { node -> hasRole(node, target.role) }
        }

        is TapTarget.At -> {
            emptyList()
        }
    }

private fun hasRole(
    node: UiNode,
    role: String?,
): Boolean = role == null || node.role.equals(role, ignoreCase = true)

private fun textMatcherOf(target: TapTarget.ByText): (UiNode) -> Boolean =
    when (target.match) {
        TextMatch.EXACT -> { node -> node.name == target.text }
        TextMatch.CONTAINS -> { node -> node.name?.contains(target.text) == true }
        TextMatch.REGEX -> regexMatcherOf(target.text)
    }

private fun regexMatcherOf(text: String): (UiNode) -> Boolean {
    val pattern = Regex(text)
    return { node -> node.name?.let { name -> containsPattern(name, pattern) } == true }
}
