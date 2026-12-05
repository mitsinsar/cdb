package com.mitsinsar.cdb.cli.gesture

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.enum
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.ScrollText
import com.mitsinsar.cdb.cli.TargetWaitText
import com.mitsinsar.cdb.cli.draftWith
import com.mitsinsar.cdb.cli.draftWithOptional
import com.mitsinsar.cdb.cli.duration.optionalDurationOption
import com.mitsinsar.cdb.cli.input.InputTargetOptions
import com.mitsinsar.cdb.cli.input.TARGET_WAIT_FLAG
import com.mitsinsar.cdb.cli.input.asksToWait
import com.mitsinsar.cdb.cli.input.chooseInputTarget
import com.mitsinsar.cdb.cli.input.draftOrUsageError
import com.mitsinsar.cdb.cli.input.targetOrUsageError
import com.mitsinsar.cdb.cli.input.targetWaitOption
import com.mitsinsar.cdb.cli.input.targetWaitOrDefault
import com.mitsinsar.cdb.cli.input.targetWaitOrUsageError
import com.mitsinsar.cdb.cli.input.targetWaitProgress
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.progress.WaitEnvironment
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.cli.selector.regexOption
import com.mitsinsar.cdb.cli.selector.roleOption
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SCROLL_DEFAULT_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_MIN_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_MIN_STEPS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal class ScrollCommand(
    private val runner: CommandRunner,
    environment: WaitEnvironment,
) : AppCommand(name = "scroll") {
    private val direction by argument(help = ScrollText.DIRECTION_HELP)
        .enum<ScrollDirection> { direction -> scrollDirectionName(direction) }
        .optional()
    private val containerOptions by InputTargetOptions(IN_FLAGS)
    private val at by tapPointOption(SCROLL_FLAGS.at, ScrollText.AT_HELP)
    private val steps by stepsOption(
        SCROLL_FLAGS.steps,
        ScrollText.stepsHelp(SCROLL_MIN_STEPS, SCROLL_MAX_STEPS, SCROLL_DEFAULT_STEPS),
        SCROLL_MIN_STEPS..SCROLL_MAX_STEPS,
    )
    private val toOptions by InputTargetOptions(SCROLL_TO_FLAGS)
    private val untilText by option(SCROLL_FLAGS.until.text, help = ScrollText.untilHelp(SCROLL_FLAGS.until.contains))
    private val isUntilSubstringMatch by option(
        SCROLL_FLAGS.until.contains,
        help = SelectorText.CONTAINS_OPTION_HELP,
    ).flag()
    private val isUntilRegex by regexOption(SCROLL_FLAGS.until.regex)
    private val untilTag by option(SCROLL_FLAGS.until.tag, help = ScrollText.UNTIL_TAG_OPTION_HELP)
    private val untilRole by roleOption(SCROLL_FLAGS.until.role)
    private val maxSteps by stepsOption(
        SCROLL_FLAGS.maxSteps,
        ScrollText.maxStepsHelp(
            SCROLL_UNTIL_MIN_STEPS..SCROLL_UNTIL_MAX_STEPS,
            SCROLL_UNTIL_DEFAULT_MAX_STEPS,
            "${SCROLL_FLAGS.until.text} or ${SCROLL_FLAGS.to.text}",
        ),
        SCROLL_UNTIL_MIN_STEPS..SCROLL_UNTIL_MAX_STEPS,
    )
    private val timeoutMs by optionalDurationOption(
        SCROLL_FLAGS.timeout,
        ScrollText.timeoutHelp(SCROLL_UNTIL_DEFAULT_TIMEOUT_MS, DurationText.CLI_FORMAT, SCROLL_FLAGS.until.text),
    )
    private val window by windowOption()
    private val requestedWaitMs by targetWaitOption()
    private val progress = targetWaitProgress(environment)

    override fun help(context: Context): String = ScrollText.HELP

    override fun helpEpilog(context: Context): String = ScrollText.EXAMPLE

    override fun run() {
        val container = containerDraft()
        val to = draftOrUsageError(toOptions.choice())
        if (to != null) return scrollTo(ScrollToRequest(to, typedFlags(), maxSteps))
        when (val choice = chooseScroll(requestedFlags(), SCROLL_FLAGS)) {
            is ScrollChoice.Steps -> scrollSteps(choice.scroll, container)
            is ScrollChoice.Until -> scrollUntil(choice.scrollUntil, container)
            is ScrollChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }
    }

    private fun containerDraft(): TargetDraft? {
        val point = at ?: return draftOrUsageError(containerOptions.choice())
        val otherTargetFlags =
            listOfNotNull(
                containerOptions.givenFlagName(),
                toOptions.givenFlagName(),
                SCROLL_FLAGS.until.text.takeIf { untilText != null },
                SCROLL_FLAGS.until.tag.takeIf { untilTag != null },
            )
        val problem = scrollAtProblem(SCROLL_FLAGS.at, otherTargetFlags)
        if (problem != null) throw UsageError(problem).apply { context = currentContext }
        return TargetDraft.Given(point)
    }

    private fun scrollTo(request: ScrollToRequest) {
        val choice =
            when (val chosen = chooseScrollTo(request, SCROLL_FLAGS.to.text)) {
                is ScrollToChoice.Chosen -> chosen
                is ScrollToChoice.Invalid -> throw UsageError(chosen.problem).apply { context = currentContext }
            }
        val waitMs = targetWaitOrDefault(requestedWaitMs)
        val draft = draftWith(choice.target) { resolved -> Command.ScrollTo(resolved, window, choice.maxSteps, waitMs) }
        val outcome =
            progress.showWhile(listOf(choice.target), waitMs) { runner.runIfSupported(options.app, draft) }
        val answer = answerOrExit<CommandResult.ScrolledTo>(outcome)
        echo(render(answer.result) { scrolledIntoViewText(answer.result) })
    }

    private fun typedFlags(): List<TypedScrollFlag> {
        val values =
            ScrollOptionValues(
                direction != null,
                untilText != null,
                untilTag != null,
                isUntilSubstringMatch,
                isUntilRegex,
                untilRole != null,
                steps != null,
                timeoutMs != null,
            )
        return typedScrollFlags(values, containerOptions.givenFlagName(), SCROLL_FLAGS)
    }

    private fun scrollSteps(
        scroll: Command.Scroll,
        container: TargetDraft?,
    ) {
        val waitMs = targetWaitOrUsageError(requestedWaitMs, container, SCROLL_WAIT_FLAGS)
        val draft =
            draftWithOptional(container) { resolved -> scroll.copy(container = resolved, targetWaitMs = waitMs) }
        val outcome = progress.showWhile(listOfNotNull(container), waitMs) { runner.runIfSupported(options.app, draft) }
        val answer = answerOrExit<CommandResult.Scrolled>(outcome)
        echo(render(answer.result) { scrolledText(answer.result, scroll.direction) })
    }

    private fun scrollUntil(
        scrollUntil: Command.ScrollUntil,
        container: TargetDraft?,
    ) {
        if (asksToWait(requestedWaitMs)) throw UsageError(waitWithUntilText()).apply { context = currentContext }
        val draft = draftWithOptional(container) { resolved -> scrollUntil.copy(container = resolved) }
        val answer = answerOrExit<CommandResult.ScrolledTo>(runner.runIfSupported(options.app, draft))
        echo(render(answer.result) { scrolledToText(answer.result) })
    }

    private fun render(
        result: CommandResult,
        text: () -> String,
    ): String {
        if (options.json) return CommandResultCodec.encode(result)
        return text()
    }

    private fun requestedFlags(): ScrollFlags {
        val selector =
            ElementSelector(untilText, isUntilSubstringMatch, isUntilRegex, untilTag, untilRole, index = null)
        return ScrollFlags(
            direction = direction,
            until = targetOrUsageError(chooseInputTarget(selector, SCROLL_FLAGS.until)),
            window = window,
            limits = ScrollLimits(steps, maxSteps, timeoutMs),
        )
    }
}

private fun waitWithUntilText(): String =
    TargetWaitText.notWithUntil(TARGET_WAIT_FLAG, SCROLL_FLAGS.until.text, SCROLL_FLAGS.timeout)
