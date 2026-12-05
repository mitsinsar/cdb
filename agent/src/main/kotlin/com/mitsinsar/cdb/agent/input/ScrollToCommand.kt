package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SCROLL_TO_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_TO_MIN_STEPS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.canWaitFor
import com.mitsinsar.cdb.protocol.text.doubleQuoted

internal const val SCROLL_TO_POINT_REFUSED_MESSAGE =
    "Scrolling an element into view needs an element, not window coordinates"

internal class ScrollToCommand(
    private val scrollIntoView: ScrollIntoView,
    private val targetWait: TargetWait,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val scrollTo = command as Command.ScrollTo
        refusalOf(scrollTo)?.let { message -> return Outcome.Failure(AgentError.BadRequest(message)) }
        val request = ScrollIntoViewRequest(scrollTo.target, scrollTo.window, scrollTo.maxSteps, client)
        val found = findTarget(request, scrollTo.targetWaitMs)
        markRefusal(scrollTo.target, found)?.let { message -> return Outcome.Failure(AgentError.BadRequest(message)) }
        return answerFor(scrollIntoView.scrollFrom(request, found))
    }

    private fun findTarget(
        request: ScrollIntoViewRequest,
        targetWaitMs: Long,
    ): IntoViewSight {
        val look = { scrollIntoView.look(request) }
        if (!canWaitFor(request.target)) return look()
        return targetWait.readUntilFound(TargetWaitRequest(targetWaitMs, request.client), look, ::isWaitableSightMiss)
    }

    private fun refusalOf(scrollTo: Command.ScrollTo): String? {
        if (scrollTo.target is TapTarget.At) return SCROLL_TO_POINT_REFUSED_MESSAGE
        if (scrollTo.maxSteps in SCROLL_TO_MIN_STEPS..SCROLL_TO_MAX_STEPS) return null
        return maxStepsOutOfRangeMessage(scrollTo.maxSteps)
    }

    private fun markRefusal(
        target: TapTarget,
        found: IntoViewSight,
    ): String? {
        if (target !is TapTarget.ByMark || found !is IntoViewSight.OutOfView) return null
        return markNotInViewMessage(target.number, found.node.name)
    }

    private fun answerFor(result: IntoViewResult): Outcome =
        when (result) {
            is IntoViewResult.InView -> scrolledToAnswer(result.node, result.steps)
            is IntoViewResult.StillScrolledOut -> Outcome.Failure(stillScrolledOutError(result.steps))
            is IntoViewResult.Stopped -> Outcome.Failure(result.error)
        }
}

private fun markNotInViewMessage(
    number: Int,
    name: String?,
): String {
    val refusal = "Marked element $number is not fully in view, and a mark can't be followed while scrolling."
    if (name == null) return refusal
    return "$refusal Use its text instead: ${doubleQuoted(name)}"
}
