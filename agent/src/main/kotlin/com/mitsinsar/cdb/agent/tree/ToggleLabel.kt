package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode

private const val LABEL_ROLE = "label"

internal fun withToggleLabels(siblings: List<UiNode>): List<UiNode> =
    siblings.map { sibling -> labelled(sibling, siblings) }

internal fun labelFor(
    toggle: UiNode,
    siblings: List<UiNode>,
): String? {
    if (toggle.name != null) return null
    val position = siblings.indexOfFirst { sibling -> sibling === toggle }
    if (position < 0) return null
    val after = siblings.drop(position + 1)
    val before = siblings.take(position).asReversed()
    val label =
        after.firstOrNull { sibling -> isRowLabelOf(toggle, sibling) }
            ?: before.firstOrNull { sibling -> isRowLabelOf(toggle, sibling) }
    return label?.name
}

private fun labelled(
    node: UiNode,
    siblings: List<UiNode>,
): UiNode {
    if (node.states.none { state -> state in checkStates }) return node
    val label = labelFor(node, siblings) ?: return node
    return node.copy(name = label)
}

private fun isRowLabelOf(
    toggle: UiNode,
    candidate: UiNode,
): Boolean =
    candidate.role == LABEL_ROLE && !candidate.name.isNullOrBlank() &&
        overlapsVertically(toggle.bounds, candidate.bounds)

private fun overlapsVertically(
    first: Bounds,
    second: Bounds,
): Boolean = first.y < second.y + second.height && second.y < first.y + first.height
