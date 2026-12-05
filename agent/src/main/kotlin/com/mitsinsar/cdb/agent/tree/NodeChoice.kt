package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.isActionableRole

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
    val choice = chooseMatchByIndex(matches, index)
    if (choice !is NodeChoice.Ambiguous) return choice
    val toggle = soleToggleAmong(choice.matches) ?: return choice
    return NodeChoice.Chosen(toggle)
}

internal fun chooseMatchByIndex(
    matches: List<UiNode>,
    index: Int?,
): NodeChoice {
    if (matches.isEmpty()) return NodeChoice.NoMatch
    if (index == null && matches.size > 1) return NodeChoice.Ambiguous(matches)
    val chosenIndex = index ?: 0
    if (chosenIndex !in matches.indices) return NodeChoice.IndexOutOfRange(chosenIndex, matches.size)
    return NodeChoice.Chosen(matches[chosenIndex])
}

private fun soleToggleAmong(matches: List<UiNode>): UiNode? {
    val (toggles, others) = matches.partition(::hasCheckState)
    val toggle = toggles.singleOrNull() ?: return null
    if (others.any { node -> isActionableRole(node.role) }) return null
    return toggle
}

internal fun indexOf(target: TapTarget): Int? =
    when (target) {
        is TapTarget.ByText -> target.index
        is TapTarget.ByTag -> target.index
        is TapTarget.ByRole -> target.index
        is TapTarget.At -> null
        is TapTarget.ByMark -> 0
    }

internal fun ambiguousError(choice: NodeChoice.Ambiguous): AgentError.Ambiguous =
    AgentError.Ambiguous(choice.matches.map(::maskPasswords))

internal fun outOfRangeError(choice: NodeChoice.IndexOutOfRange): AgentError.BadRequest =
    AgentError.BadRequest("Index ${choice.index} is out of range; ${choice.matchCount} elements match")
