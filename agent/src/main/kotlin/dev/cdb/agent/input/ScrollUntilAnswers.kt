package dev.cdb.agent.input

import dev.cdb.agent.tree.closestTo
import dev.cdb.agent.tree.maskPasswords
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.NotFoundReason
import dev.cdb.protocol.response.Response.Outcome
import dev.cdb.protocol.tree.UiNode

internal fun scrolledToAnswer(
    node: UiNode,
    steps: Int,
): Outcome = Outcome.Success(CommandResult.ScrolledTo(maskPasswords(node), steps))

internal fun partialReadAnswer(): Outcome = Outcome.Failure(AgentError.Timeout(PARTIAL_TREE_MESSAGE))

internal data class ScrollMiss(
    val target: TapTarget,
    val seenTexts: Set<String>,
    val steps: Int,
)

internal fun endOfScrollAnswer(miss: ScrollMiss): Outcome {
    val error = AgentError.NotFound(closestOf(miss), MissingSubject.ELEMENT, NotFoundReason.END_OF_SCROLL, miss.steps)
    return Outcome.Failure(error)
}

internal fun runOutAnswer(miss: ScrollMiss): Outcome =
    Outcome.Failure(AgentError.Timeout(notFoundAfterStepsMessage(miss.steps, miss.target), closestOf(miss)))

private fun closestOf(miss: ScrollMiss): List<String> = closestTo(miss.seenTexts, miss.target)

internal fun clientLeftAnswer(steps: Int): Outcome =
    Outcome.Failure(AgentError.Timeout(scrollUntilClientLeftMessage(steps)))
