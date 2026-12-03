package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.check.CheckRequest
import com.mitsinsar.cdb.agent.check.CheckVerdict
import com.mitsinsar.cdb.agent.check.evaluateCheck
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.WaitOutcome

internal fun evaluateHolds(
    target: TapTarget,
    check: ElementCheck,
    snapshot: WaitSnapshot,
): WaitEvaluation {
    if (target is TapTarget.At) return needsElement()
    return when (val verdict = evaluateCheck(snapshot.windows, snapshot.isComplete, CheckRequest(target, check))) {
        is CheckVerdict.Passed -> WaitEvaluation.Met(outcomeOf(verdict))
        is CheckVerdict.Failed, CheckVerdict.Incomplete -> WaitEvaluation.NotYet(emptyList())
        is CheckVerdict.NotFound -> WaitEvaluation.NotYet(verdict.closest)
        is CheckVerdict.Ambiguous -> WaitEvaluation.Error(AgentError.Ambiguous(verdict.matches))
    }
}

private fun outcomeOf(verdict: CheckVerdict.Passed): WaitOutcome =
    verdict.node?.let { node -> WaitOutcome.Found(node) } ?: WaitOutcome.Gone
