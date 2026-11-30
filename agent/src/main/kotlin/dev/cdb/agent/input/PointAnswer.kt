package dev.cdb.agent.input

import dev.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import dev.cdb.protocol.tree.UiNode

internal fun answerForPoint(
    point: TargetPoint,
    timeoutMessage: String,
    succeed: (UiNode?) -> CommandResult,
): Outcome =
    when (point) {
        is TargetPoint.Pointed -> Outcome.Success(succeed(point.node))
        is TargetPoint.Refused -> Outcome.Failure(point.error)
        TargetPoint.Abandoned -> Outcome.Failure(AgentError.Timeout(timeoutMessage))
        TargetPoint.FocusBeingAnnounced -> Outcome.Failure(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE))
    }
