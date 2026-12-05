package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode

private const val LABEL_ROLE = "label"

internal fun withToggleLabels(siblings: List<ReadNode>): List<UiNode> {
    val nodes = siblings.map { sibling -> sibling.node }
    return siblings.map { sibling -> labelled(sibling, nodes) }
}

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
    sibling: ReadNode,
    nodes: List<UiNode>,
): UiNode {
    if (!sibling.hasComposeCheckState) return sibling.node
    val label = labelFor(sibling.node, nodes) ?: return sibling.node
    return sibling.node.copy(name = label)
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
