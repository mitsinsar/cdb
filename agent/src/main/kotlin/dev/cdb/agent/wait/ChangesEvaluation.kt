package dev.cdb.agent.wait

import dev.cdb.agent.tree.NodeChoice
import dev.cdb.agent.tree.chooseNode
import dev.cdb.agent.tree.closestIn
import dev.cdb.agent.tree.findMatches
import dev.cdb.agent.tree.indexOf
import dev.cdb.agent.tree.maskPasswords
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.WaitOutcome

internal fun evaluateChanges(
    target: TapTarget,
    snapshot: WaitSnapshot,
    baseline: ChangeSnapshot?,
): WaitEvaluation {
    if (target is TapTarget.At) return needsElement()
    val choice = chooseNode(findMatches(snapshot.windows, target), indexOf(target))
    if (baseline == null) return startWatching(choice, snapshot, target)
    if (choice !is NodeChoice.Chosen) return WaitEvaluation.NotYet(closestIn(snapshot.windows, target))
    if (changeSnapshotOf(choice.node) == baseline) return WaitEvaluation.NotYet(emptyList())
    return WaitEvaluation.Met(WaitOutcome.Changed(maskPasswords(choice.node)))
}

private fun startWatching(
    choice: NodeChoice,
    snapshot: WaitSnapshot,
    target: TapTarget,
): WaitEvaluation =
    when (choice) {
        is NodeChoice.Chosen -> WaitEvaluation.Watching(changeSnapshotOf(choice.node))
        NodeChoice.NoMatch -> missingAtStart(snapshot, target)
        is NodeChoice.Ambiguous -> WaitEvaluation.Error(AgentError.Ambiguous(choice.matches.map(::maskPasswords)))
        is NodeChoice.IndexOutOfRange -> WaitEvaluation.Error(AgentError.BadRequest(outOfRangeMessage(choice)))
    }

private fun missingAtStart(
    snapshot: WaitSnapshot,
    target: TapTarget,
): WaitEvaluation {
    if (!snapshot.isComplete) return WaitEvaluation.NotYet(closestIn(snapshot.windows, target))
    return WaitEvaluation.Error(AgentError.NotFound(closestIn(snapshot.windows, target), MissingSubject.ELEMENT))
}

private fun outOfRangeMessage(choice: NodeChoice.IndexOutOfRange): String =
    "Index ${choice.index} is out of range; ${choice.matchCount} elements match"
