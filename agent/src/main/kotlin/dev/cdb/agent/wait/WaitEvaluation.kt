package dev.cdb.agent.wait

import dev.cdb.agent.tree.closestIn
import dev.cdb.agent.tree.findMatches
import dev.cdb.agent.tree.maskPasswords
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WaitCondition
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.WaitOutcome
import dev.cdb.protocol.tree.UiNode

internal sealed interface WaitEvaluation {
    data class Met(
        val outcome: WaitOutcome,
    ) : WaitEvaluation

    data class NotYet(
        val closest: List<String>,
    ) : WaitEvaluation

    data class Watching(
        val baseline: ChangeSnapshot,
    ) : WaitEvaluation

    data class Error(
        val error: AgentError,
    ) : WaitEvaluation
}

internal const val WAIT_NEEDS_ELEMENT_MESSAGE = "Waiting for an element needs a text or tag selector"
internal const val WAIT_HOLDS_UNSUPPORTED_MESSAGE = "This agent does not check values or states yet"
internal const val WAIT_IDLE_MESSAGE = "Idle is judged from the app's recomposers, not from the tree"

internal fun evaluate(
    condition: WaitCondition,
    snapshot: WaitSnapshot,
    baseline: ChangeSnapshot?,
): WaitEvaluation =
    when (condition) {
        is WaitCondition.Appears -> evaluateAppears(condition.target, snapshot)
        is WaitCondition.Gone -> evaluateGone(condition.target, snapshot)
        is WaitCondition.Changes -> evaluateChanges(condition.target, snapshot, baseline)
        is WaitCondition.Holds -> WaitEvaluation.Error(AgentError.BadRequest(WAIT_HOLDS_UNSUPPORTED_MESSAGE))
        WaitCondition.Idle -> WaitEvaluation.Error(AgentError.Internal(WAIT_IDLE_MESSAGE))
    }

private fun evaluateAppears(
    target: TapTarget,
    snapshot: WaitSnapshot,
): WaitEvaluation {
    if (target is TapTarget.At) return needsElement()
    val node = pickMatch(findMatches(snapshot.windows, target), target)
    if (node == null) return WaitEvaluation.NotYet(closestIn(snapshot.windows, target))
    return WaitEvaluation.Met(WaitOutcome.Found(maskPasswords(node)))
}

private fun evaluateGone(
    target: TapTarget,
    snapshot: WaitSnapshot,
): WaitEvaluation {
    if (target is TapTarget.At) return needsElement()
    val isStillShown = findMatches(snapshot.windows, target).isNotEmpty()
    if (isStillShown || !snapshot.isComplete) return WaitEvaluation.NotYet(emptyList())
    return WaitEvaluation.Met(WaitOutcome.Gone)
}

internal fun needsElement(): WaitEvaluation = WaitEvaluation.Error(AgentError.BadRequest(WAIT_NEEDS_ELEMENT_MESSAGE))
