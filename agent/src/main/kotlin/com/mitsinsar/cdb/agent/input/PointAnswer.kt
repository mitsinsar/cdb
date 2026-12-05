package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun answerForPoint(
    point: TargetPoint,
    timeoutMessage: String,
    succeed: (UiNode?, Int) -> CommandResult,
): Outcome =
    answerAfterPointing(point, timeoutMessage) { pointed ->
        Outcome.Success(succeed(pointed.node, pointed.scrolledSteps))
    }

internal fun answerAfterPointing(
    point: TargetPoint,
    timeoutMessage: String,
    act: (TargetPoint.Pointed) -> Outcome,
): Outcome =
    when (point) {
        is TargetPoint.Pointed -> act(point)
        is TargetPoint.Refused -> Outcome.Failure(point.error)
        TargetPoint.ScrolledOut -> Outcome.Failure(stillScrolledOutError(0))
        TargetPoint.Abandoned -> Outcome.Failure(AgentError.Timeout(timeoutMessage))
        TargetPoint.FocusBeingAnnounced -> Outcome.Failure(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE))
    }
