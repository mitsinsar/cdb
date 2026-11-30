package dev.cdb.agent.check

import dev.cdb.agent.tree.NodeChoice
import dev.cdb.agent.tree.chooseNode
import dev.cdb.agent.tree.closestIn
import dev.cdb.agent.tree.findMatches
import dev.cdb.agent.tree.indexOf
import dev.cdb.agent.tree.maskedLeaf
import dev.cdb.agent.tree.textMatcherOf
import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

private class Candidates(
    val matches: List<UiNode>,
    val index: Int?,
    val closest: () -> List<String>,
)

internal fun evaluateCheck(
    windows: List<WindowTree>,
    isComplete: Boolean,
    request: CheckRequest,
): CheckVerdict {
    val matches = findMatches(windows, request.target).map(::maskedLeaf)
    val candidates = Candidates(matches, indexOf(request.target)) { closestIn(windows, request.target) }
    return when (request.check) {
        ElementCheck.Gone -> evaluateGone(matches, isComplete)
        ElementCheck.Exists -> evaluateExists(candidates)
        is ElementCheck.HasValue -> evaluateOne(candidates) { node -> hasValue(node, request.check) }
        is ElementCheck.HasState -> evaluateOne(candidates) { node -> hasState(node, request.check) }
    }
}

private fun evaluateGone(
    matches: List<UiNode>,
    isComplete: Boolean,
): CheckVerdict {
    if (matches.isNotEmpty()) return CheckVerdict.Failed(matches.first())
    if (!isComplete) return CheckVerdict.Incomplete
    return CheckVerdict.Passed(null)
}

private fun evaluateExists(candidates: Candidates): CheckVerdict {
    val node = candidates.matches.getOrNull(candidates.index ?: 0) ?: return CheckVerdict.NotFound(candidates.closest())
    return CheckVerdict.Passed(node)
}

private fun evaluateOne(
    candidates: Candidates,
    holds: (UiNode) -> Boolean,
): CheckVerdict =
    when (val choice = chooseNode(candidates.matches, candidates.index)) {
        is NodeChoice.Chosen -> verdictOf(choice.node, holds)
        is NodeChoice.Ambiguous -> CheckVerdict.Ambiguous(choice.matches)
        is NodeChoice.IndexOutOfRange, NodeChoice.NoMatch -> CheckVerdict.NotFound(candidates.closest())
    }

private fun verdictOf(
    node: UiNode,
    holds: (UiNode) -> Boolean,
): CheckVerdict = if (holds(node)) CheckVerdict.Passed(node) else CheckVerdict.Failed(node)

private fun hasValue(
    node: UiNode,
    check: ElementCheck.HasValue,
): Boolean {
    val value = node.value ?: return false
    return textMatcherOf(check.text, check.match)(value)
}

private fun hasState(
    node: UiNode,
    check: ElementCheck.HasState,
): Boolean = (check.state in node.states) == check.isExpected
