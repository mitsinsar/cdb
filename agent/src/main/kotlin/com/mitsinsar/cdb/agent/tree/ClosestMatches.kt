package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal const val CLOSEST_LIMIT = 3

internal fun closestIn(
    windows: List<WindowTree>,
    target: TapTarget,
): List<String> = closestTo(candidateTextsOf(windows, target), target)

internal fun closestWindowTitles(
    showingTitles: List<String>,
    selector: WindowSelector?,
): List<String> =
    when (selector) {
        is WindowSelector.ByTitle -> rankClosest(showingTitles, selector.title, CLOSEST_LIMIT)
        is WindowSelector.ByIndex, null -> showingTitles
    }

internal fun rankClosest(
    candidates: List<String>,
    text: String,
    limit: Int,
): List<String> {
    val wanted = text.lowercase()
    val byDistance = compareBy<String> { candidate -> editDistance(candidate.lowercase(), wanted) }
    return candidates
        .distinct()
        .sortedWith(byDistance.thenBy { candidate -> candidate })
        .take(limit)
}

private fun editDistance(
    from: String,
    to: String,
): Int {
    val firstRow = IntArray(to.length + 1) { index -> index }
    val lastRow = from.fold(firstRow) { previousRow, fromChar -> nextRow(previousRow, fromChar, to) }
    return lastRow[to.length]
}

private fun nextRow(
    previousRow: IntArray,
    fromChar: Char,
    to: String,
): IntArray {
    val row = IntArray(to.length + 1)
    row[0] = previousRow[0] + 1
    for (toIndex in to.indices) {
        val substitutionCost = if (fromChar == to[toIndex]) 0 else 1
        val deletion = previousRow[toIndex + 1] + 1
        val insertion = row[toIndex] + 1
        row[toIndex + 1] = minOf(deletion, insertion, previousRow[toIndex] + substitutionCost)
    }
    return row
}

internal fun candidateTextsOf(
    windows: List<WindowTree>,
    target: TapTarget,
): List<String> =
    when (target) {
        is TapTarget.ByText -> showingNodes(windows).mapNotNull { node -> node.name }
        is TapTarget.ByTag -> showingNodes(windows).mapNotNull { node -> node.testTag }
        is TapTarget.ByRole -> showingNodes(windows).map { node -> node.role }
        is TapTarget.At -> emptyList()
        is TapTarget.ByMark -> namesAtMark(windows, target.element)
    }

internal fun closestTo(
    candidates: Collection<String>,
    target: TapTarget,
): List<String> =
    when (target) {
        is TapTarget.ByText -> rankClosest(candidates.toList(), target.text, CLOSEST_LIMIT)
        is TapTarget.ByTag -> rankClosest(candidates.toList(), target.tag, CLOSEST_LIMIT)
        is TapTarget.ByRole -> rankClosest(candidates.toList(), target.role, CLOSEST_LIMIT)
        is TapTarget.At -> emptyList()
        is TapTarget.ByMark -> candidates.take(CLOSEST_LIMIT)
    }
