package dev.cdb.agent.input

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

internal fun endOfScrollAnswer(
    closest: List<String>,
    steps: Int,
): Outcome = Outcome.Failure(AgentError.NotFound(closest, MissingSubject.ELEMENT, NotFoundReason.END_OF_SCROLL, steps))

internal fun runOutAnswer(
    target: TapTarget,
    steps: Int,
    closest: List<String>,
): Outcome = Outcome.Failure(AgentError.Timeout(notFoundAfterStepsMessage(steps, target), closest))

internal fun clientLeftAnswer(steps: Int): Outcome =
    Outcome.Failure(AgentError.Timeout(scrollUntilClientLeftMessage(steps)))
