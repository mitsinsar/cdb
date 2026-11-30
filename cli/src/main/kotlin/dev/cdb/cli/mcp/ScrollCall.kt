package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.gesture.ScrollChoice
import dev.cdb.cli.gesture.ScrollFlags
import dev.cdb.cli.gesture.ScrollLimits
import dev.cdb.cli.gesture.chooseScroll
import dev.cdb.cli.gesture.scrolledText
import dev.cdb.cli.gesture.scrolledToText
import dev.cdb.cli.input.InputTargetChoice
import dev.cdb.cli.input.chooseInputTarget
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
    return when (val container = chooseInputTarget(selector, SCROLL_PARAMETERS.container)) {
        is InputTargetChoice.Chosen -> scrollUntilChosen(request, container.target, runner)
        is InputTargetChoice.Invalid -> ToolAnswer.InvalidArguments(container.problem)
    }
}

private fun scrollUntilChosen(
    request: ScrollRequest,
    container: TapTarget?,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.until, request.contains, request.regex, request.untilTag, request.role, index = null)
    return when (val until = chooseInputTarget(selector, SCROLL_PARAMETERS.until)) {
        is InputTargetChoice.Chosen -> scrollChosen(request, scrollFlagsOf(request, container, until.target), runner)
        is InputTargetChoice.Invalid -> ToolAnswer.InvalidArguments(until.problem)
    }
}

private fun scrollFlagsOf(
    request: ScrollRequest,
    container: TapTarget?,
    until: TapTarget?,
): ScrollFlags =
    ScrollFlags(
        direction = request.direction,
        container = container,
        until = until,
        window = windowOf(request.window),
        limits = ScrollLimits(request.steps, request.maxSteps, request.timeoutMs),
    )

private fun scrollChosen(
    request: ScrollRequest,
    flags: ScrollFlags,
    runner: CommandRunner,
): ToolAnswer =
    when (val choice = chooseScroll(flags, SCROLL_PARAMETERS)) {
        is ScrollChoice.Steps -> scrollBySteps(request, choice.scroll, runner)
        is ScrollChoice.Until -> scrollUntilShows(request, choice.scrollUntil, runner)
        is ScrollChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }

private fun scrollBySteps(
    request: ScrollRequest,
    scroll: Command.Scroll,
    runner: CommandRunner,
): ToolAnswer =
    typedOutcomeOf<CommandResult.Scrolled>(runner.runIfSupported(request.app, scroll)).toAnswer { answer ->
        succeeded(scrolledText(answer.result, scroll.direction), CommandResultCodec.encodeObject(answer.result))
    }

private fun scrollUntilShows(
    request: ScrollRequest,
    scrollUntil: Command.ScrollUntil,
    runner: CommandRunner,
): ToolAnswer =
    typedOutcomeOf<CommandResult.ScrolledTo>(runner.runIfSupported(request.app, scrollUntil)).toAnswer { answer ->
        succeeded(scrolledToText(answer.result), CommandResultCodec.encodeObject(answer.result))
    }
