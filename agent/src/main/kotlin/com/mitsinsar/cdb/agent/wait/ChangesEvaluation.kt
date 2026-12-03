package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.tree.NodeChoice
import com.mitsinsar.cdb.agent.tree.chooseNode
import com.mitsinsar.cdb.agent.tree.closestIn
import com.mitsinsar.cdb.agent.tree.findMatches
import com.mitsinsar.cdb.agent.tree.indexOf
import com.mitsinsar.cdb.agent.tree.maskPasswords
import com.mitsinsar.cdb.agent.tree.outOfRangeError
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.WaitOutcome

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
        is NodeChoice.IndexOutOfRange -> WaitEvaluation.Error(outOfRangeError(choice))
    }

private fun missingAtStart(
    snapshot: WaitSnapshot,
    target: TapTarget,
): WaitEvaluation {
    if (!snapshot.isComplete) return WaitEvaluation.NotYet(closestIn(snapshot.windows, target))
    return WaitEvaluation.Error(AgentError.NotFound(closestIn(snapshot.windows, target), MissingSubject.ELEMENT))
}
