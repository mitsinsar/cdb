package dev.cdb.agent.tree

import dev.cdb.protocol.tree.UiNode

internal sealed interface NodeChoice {
    data class Chosen(
        val node: UiNode,
    ) : NodeChoice

    data object NoMatch : NodeChoice

    data class Ambiguous(
        val matches: List<UiNode>,
    ) : NodeChoice

    data class IndexOutOfRange(
        val index: Int,
        val matchCount: Int,
    ) : NodeChoice
}

internal fun chooseNode(
    matches: List<UiNode>,
    index: Int?,
): NodeChoice {
    if (matches.isEmpty()) return NodeChoice.NoMatch
    if (index == null && matches.size > 1) return NodeChoice.Ambiguous(matches)
    val chosenIndex = index ?: 0
    if (chosenIndex !in matches.indices) return NodeChoice.IndexOutOfRange(chosenIndex, matches.size)
    return NodeChoice.Chosen(matches[chosenIndex])
}
