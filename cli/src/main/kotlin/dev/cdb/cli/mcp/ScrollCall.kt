package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.draftWithOptional
import dev.cdb.cli.gesture.ScrollChoice
import dev.cdb.cli.gesture.ScrollFlags
import dev.cdb.cli.gesture.ScrollLimits
import dev.cdb.cli.gesture.chooseScroll
import dev.cdb.cli.gesture.scrolledText
import dev.cdb.cli.gesture.scrolledToText
import dev.cdb.cli.input.InputDraftChoice
import dev.cdb.cli.input.InputTargetChoice
import dev.cdb.cli.input.InputTargetInput
import dev.cdb.cli.input.chooseInputDraft
import dev.cdb.cli.input.chooseInputTarget
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.ScrollRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun scrollElement(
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
        is InputDraftChoice.Chosen -> scrollUntilChosen(request, container.target, runner)
        is InputDraftChoice.Invalid -> ToolAnswer.InvalidArguments(container.problem)
    }
}

private fun scrollUntilChosen(
    request: ScrollRequest,
    container: TargetDraft?,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.until, request.contains, request.regex, request.untilTag, request.role, index = null)
    return when (val until = chooseInputTarget(selector, SCROLL_PARAMETERS.until)) {
        is InputTargetChoice.Chosen -> scrollChosen(ScrollCall(request, container, runner), until.target)
        is InputTargetChoice.Invalid -> ToolAnswer.InvalidArguments(until.problem)
    }
}

private data class ScrollCall(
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
        container = null,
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
    val draft = draftWithOptional(call.container) { resolved -> scroll.copy(container = resolved) }
    val outcome = call.runner.runIfSupported(call.request.app, draft)
    return typedOutcomeOf<CommandResult.Scrolled>(outcome).toAnswer { answer ->
        succeeded(scrolledText(answer.result, scroll.direction), CommandResultCodec.encodeObject(answer.result))
    }
}

private fun scrollUntilShows(
    call: ScrollCall,
    scrollUntil: Command.ScrollUntil,
): ToolAnswer {
    val draft = draftWithOptional(call.container) { resolved -> scrollUntil.copy(container = resolved) }
    val outcome = call.runner.runIfSupported(call.request.app, draft)
    return typedOutcomeOf<CommandResult.ScrolledTo>(outcome).toAnswer { answer ->
        succeeded(scrolledToText(answer.result), CommandResultCodec.encodeObject(answer.result))
    }
}
