package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.protocol.request.FIRST_MARK_NUMBER
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerArea
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.clipInside
import com.mitsinsar.cdb.protocol.tree.isActionableRole
import com.mitsinsar.cdb.protocol.tree.isSamePlace
import com.mitsinsar.cdb.protocol.tree.isWindowLevelRole
import com.mitsinsar.cdb.protocol.tree.layerAreasOf
import com.mitsinsar.cdb.protocol.tree.layerIndexOf
import com.mitsinsar.cdb.protocol.tree.shownPart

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
    val areas = layerAreasOf(window)
    val candidates =
        candidatesUnder(window.root, WalkContext(clip = window.root.bounds, numberedAncestor = null))
            .filterNot { candidate -> isUnderHigherLayer(candidate, areas) }
            .sortedByDescending { candidate -> layerIndexOf(candidate.node) }
    val numbered =
        candidates.take(limit).mapIndexed { index, candidate ->
            NumberedNode(FIRST_MARK_NUMBER + index, candidate.node.copy(children = emptyList()), candidate.visibleBox)
        }
    return MarkChoice(numbered, candidates.size - numbered.size)
}

private data class WalkContext(
    val clip: Bounds?,
    val numberedAncestor: UiNode?,
)

private data class Candidate(
    val node: UiNode,
    val visibleBox: Bounds,
)

// A tap on a numbered element goes to the centre of its bounds, so an element is offered only when that point, and
// not just part of its visible box, is outside every layer above it.
private fun isUnderHigherLayer(
    candidate: Candidate,
    areas: List<LayerArea>,
): Boolean {
    val ownLayer = layerIndexOf(candidate.node)
    val isCentreCovered = isPointCovered(candidate.node.bounds.center, ownLayer, areas)
    return isCentreCovered || isCovered(candidate.visibleBox, ownLayer, areas)
}

private fun candidatesUnder(
    node: UiNode,
    context: WalkContext,
): List<Candidate> {
    val own = candidateOf(node, context)
    val childContext =
        WalkContext(
            clip = clipInside(node, context.clip),
            numberedAncestor = own?.node ?: context.numberedAncestor,
        )
    return listOfNotNull(own) + node.children.flatMap { child -> candidatesUnder(child, childContext) }
}

private fun candidateOf(
    node: UiNode,
    context: WalkContext,
): Candidate? {
    if (!isWorthNumbering(node)) return null
    val visibleBox = shownPart(node.bounds, context.clip)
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
