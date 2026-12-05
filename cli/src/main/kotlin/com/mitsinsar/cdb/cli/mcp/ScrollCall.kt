package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.TargetWaitText
import com.mitsinsar.cdb.cli.draftWithOptional
import com.mitsinsar.cdb.cli.gesture.ScrollChoice
import com.mitsinsar.cdb.cli.gesture.ScrollFlags
import com.mitsinsar.cdb.cli.gesture.ScrollLimits
import com.mitsinsar.cdb.cli.gesture.chooseScroll
import com.mitsinsar.cdb.cli.gesture.scrollAtProblem
import com.mitsinsar.cdb.cli.gesture.scrolledText
import com.mitsinsar.cdb.cli.gesture.scrolledToText
import com.mitsinsar.cdb.cli.input.InputDraftChoice
import com.mitsinsar.cdb.cli.input.InputTargetChoice
import com.mitsinsar.cdb.cli.input.InputTargetInput
import com.mitsinsar.cdb.cli.input.asksToWait
import com.mitsinsar.cdb.cli.input.chooseInputDraft
import com.mitsinsar.cdb.cli.input.chooseInputTarget
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.ScrollRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal fun scrollElement(
    request: ScrollRequest,
    runner: CommandRunner,
): ToolAnswer {
    val point = request.at ?: return scrollInContainer(request, runner)
    val problem = scrollAtProblem(SCROLL_PARAMETERS.at, otherScrollTargetParameters(request))
    if (problem != null) return ToolAnswer.InvalidArguments(problem)
    return scrollWithTargets(ScrollCall(request, TargetDraft.Given(point), runner))
}

private fun scrollInContainer(
    request: ScrollRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(
            request.inText,
            request.inContains,
            request.inRegex,
            request.inTag,
            request.inRole,
            request.inIndex,
        )
    val input = InputTargetInput(selector, request.inMark)
    return when (val container = chooseInputDraft(input, SCROLL_CONTAINER_PARAMETERS)) {
        is InputDraftChoice.Chosen -> scrollWithTargets(ScrollCall(request, container.target, runner))
        is InputDraftChoice.Invalid -> ToolAnswer.InvalidArguments(container.problem)
    }
}

private fun scrollWithTargets(call: ScrollCall): ToolAnswer {
    val selectors = scrollSelectors(call.request)
    val input = InputTargetInput(selectors.to, call.request.toMark)
    return when (val to = chooseInputDraft(input, SCROLL_TO_PARAMETERS)) {
        is InputDraftChoice.Chosen -> scrollToOrUntil(call, to.target, selectors.until)
        is InputDraftChoice.Invalid -> ToolAnswer.InvalidArguments(to.problem)
    }
}

private fun scrollToOrUntil(
    call: ScrollCall,
    to: TargetDraft?,
    untilSelector: ElementSelector,
): ToolAnswer {
    if (to != null) return scrollToTarget(call, to)
    return when (val until = chooseInputTarget(untilSelector, SCROLL_PARAMETERS.until)) {
        is InputTargetChoice.Chosen -> scrollChosen(call, until.target)
        is InputTargetChoice.Invalid -> ToolAnswer.InvalidArguments(until.problem)
    }
}

internal data class ScrollCall(
    val request: ScrollRequest,
    val container: TargetDraft?,
    val runner: CommandRunner,
)

private fun scrollFlagsOf(
    request: ScrollRequest,
    until: TapTarget?,
): ScrollFlags =
    ScrollFlags(
        direction = request.direction,
        until = until,
        window = windowOf(request.window),
        limits = ScrollLimits(request.steps, request.maxSteps, request.timeoutMs),
    )

private fun scrollChosen(
    call: ScrollCall,
    until: TapTarget?,
): ToolAnswer =
    when (val choice = chooseScroll(scrollFlagsOf(call.request, until), SCROLL_PARAMETERS)) {
        is ScrollChoice.Steps -> scrollBySteps(call, choice.scroll)
        is ScrollChoice.Until -> scrollUntilShows(call, choice.scrollUntil)
        is ScrollChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }

private fun scrollBySteps(
    call: ScrollCall,
    scroll: Command.Scroll,
): ToolAnswer {
    val requested = RequestedWait(SCROLL_WAIT_PARAMETERS, call.request.waitMs)
    return sendWithTargetWait(requested, call.container) { target -> sendScroll(call, scroll, target.waitMs) }
}

private fun sendScroll(
    call: ScrollCall,
    scroll: Command.Scroll,
    waitMs: Long,
): ToolAnswer {
    val draft =
        draftWithOptional(call.container) { resolved -> scroll.copy(container = resolved, targetWaitMs = waitMs) }
    val outcome = call.runner.runIfSupported(call.request.app, draft)
    return typedOutcomeOf<CommandResult.Scrolled>(outcome).toAnswer { answer ->
        succeeded(scrolledText(answer.result, scroll.direction), CommandResultCodec.encodeObject(answer.result))
    }
}

private fun scrollUntilShows(
    call: ScrollCall,
    scrollUntil: Command.ScrollUntil,
): ToolAnswer {
    if (asksToWait(call.request.waitMs)) return ToolAnswer.InvalidArguments(waitWithUntil())
    val draft = draftWithOptional(call.container) { resolved -> scrollUntil.copy(container = resolved) }
    val outcome = call.runner.runIfSupported(call.request.app, draft)
    return typedOutcomeOf<CommandResult.ScrolledTo>(outcome).toAnswer { answer ->
        succeeded(scrolledToText(answer.result), CommandResultCodec.encodeObject(answer.result))
    }
}

private fun waitWithUntil(): String =
    TargetWaitText.notWithUntil(TARGET_WAIT_PARAMETER, SCROLL_PARAMETERS.until.text, SCROLL_PARAMETERS.timeout)
