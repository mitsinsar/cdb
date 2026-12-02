package dev.cdb.cli.marks

import dev.cdb.protocol.request.FIRST_MARK_NUMBER
import dev.cdb.protocol.request.isSamePlace
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import dev.cdb.protocol.tree.isActionableRole
import dev.cdb.protocol.tree.isScrollPaneRole
import dev.cdb.protocol.tree.isWindowLevelRole
import kotlin.math.max
import kotlin.math.min

internal const val MARKS_MAX = 150
internal const val MARK_MIN_VISIBLE_SIZE = 4.0

internal data class MarkChoice(
    val nodes: List<NumberedNode>,
    val unnumberedCount: Int,
) {
    fun toMarkSet(window: Int): MarkSet =
        MarkSet(window, nodes.map { numbered -> Mark(numbered.number, numbered.element) })
}

internal fun chooseMarks(
    window: WindowTree,
    limit: Int = MARKS_MAX,
): MarkChoice {
    val candidates = candidatesUnder(window.root, WalkContext(clip = window.root.bounds, numberedAncestor = null))
    val numbered =
        candidates.take(limit).mapIndexed { index, candidate ->
            NumberedNode(FIRST_MARK_NUMBER + index, candidate.node.copy(children = emptyList()), candidate.visibleBox)
        }
    return MarkChoice(numbered, candidates.size - numbered.size)
}

private data class WalkContext(
    val clip: Bounds,
    val numberedAncestor: UiNode?,
)

private data class Candidate(
    val node: UiNode,
    val visibleBox: Bounds,
)

private fun candidatesUnder(
    node: UiNode,
    context: WalkContext,
): List<Candidate> {
    val own = candidateOf(node, context)
    val childContext =
        WalkContext(
            clip = if (isScrollPaneRole(node.role)) intersection(context.clip, node.bounds) else context.clip,
            numberedAncestor = own?.node ?: context.numberedAncestor,
        )
    return listOfNotNull(own) + node.children.flatMap { child -> candidatesUnder(child, childContext) }
}

private fun candidateOf(
    node: UiNode,
    context: WalkContext,
): Candidate? {
    if (!isWorthNumbering(node)) return null
    val visibleBox = intersection(node.bounds, context.clip)
    if (!isLargeEnough(visibleBox)) return null
    if (isPartOf(node, context.numberedAncestor)) return null
    return Candidate(node, visibleBox)
}

private fun isWorthNumbering(node: UiNode): Boolean =
    NodeState.SHOWING in node.states &&
        !isWindowLevelRole(node.role) &&
        (!node.name.isNullOrEmpty() || !node.testTag.isNullOrEmpty() || isActionableRole(node.role))

private fun isLargeEnough(box: Bounds): Boolean =
    box.width >= MARK_MIN_VISIBLE_SIZE && box.height >= MARK_MIN_VISIBLE_SIZE

private fun isPartOf(
    node: UiNode,
    ancestor: UiNode?,
): Boolean {
    if (ancestor == null) return false
    if (isSamePlace(node.bounds, ancestor.bounds)) return true
    return !isActionableRole(node.role) && isOwnText(node.name, ancestor.name)
}

private fun isOwnText(
    name: String?,
    ancestorName: String?,
): Boolean = !name.isNullOrEmpty() && ancestorName?.contains(name) == true

private fun intersection(
    first: Bounds,
    second: Bounds,
): Bounds {
    val left = max(first.x, second.x)
    val top = max(first.y, second.y)
    val right = min(first.x + first.width, second.x + second.width)
    val bottom = min(first.y + first.height, second.y + second.height)
    return Bounds(left, top, max(0.0, right - left), max(0.0, bottom - top))
}
