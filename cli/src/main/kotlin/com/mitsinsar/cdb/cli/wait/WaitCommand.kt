package com.mitsinsar.cdb.cli.wait

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.validate
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.cli.WaitText
import com.mitsinsar.cdb.cli.check.CheckOptions
import com.mitsinsar.cdb.cli.duration.durationOption
import com.mitsinsar.cdb.cli.progress.SystemProgressHost
import com.mitsinsar.cdb.cli.progress.WaitEnvironment
import com.mitsinsar.cdb.cli.progress.WaitProgress
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.cli.selector.markOption
import com.mitsinsar.cdb.cli.selector.regexOption
import com.mitsinsar.cdb.cli.selector.roleOption
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.client.wait.DEFAULT_WAIT_QUIET_FOR_MS
import com.mitsinsar.cdb.client.wait.DEFAULT_WAIT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_WAIT_POLL_MS
import com.mitsinsar.cdb.protocol.request.SHORTEST_WAIT_POLL_MS
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class WaitCommand(
    private val runner: CommandRunner,
    private val environment: WaitEnvironment,
) : AppCommand(name = "wait") {
    private val text by argument(
        help = GestureText.textHelp(WaitText.ELEMENT_VERB, WAIT_FLAGS.selector.contains),
    ).optional()
    private val isSubstringMatch by option(
        WAIT_FLAGS.selector.contains,
        help = SelectorText.CONTAINS_OPTION_HELP,
    ).flag()
    private val isRegex by regexOption(WAIT_FLAGS.selector.regex)
    private val tag by option(WAIT_FLAGS.selector.tag, help = WaitText.TAG_OPTION_HELP)
    private val role by roleOption(WAIT_FLAGS.selector.role)
    private val index by option(
        WAIT_FLAGS.selector.index,
        help = waitIndexHelp(WAIT_FLAGS.changes, WAIT_FLAGS.gone),
    ).int().restrictTo(min = 0)
    private val checkOptions by CheckOptions()
    private val isGone by option(WAIT_FLAGS.gone, help = WaitText.GONE_OPTION_HELP).flag()
    private val isChanges by option(WAIT_FLAGS.changes, help = WaitText.CHANGES_OPTION_HELP).flag()
    private val isIdle by option(WAIT_FLAGS.idle, help = WaitText.IDLE_OPTION_HELP).flag()
    private val mark by markOption(WAIT_FLAGS.mark, GestureText.markHelp(WaitText.ELEMENT_VERB))
    private val window by windowOption()
    private val timeoutMs by durationOption(
        "--timeout",
        WaitText.timeoutHelp(DEFAULT_WAIT_TIMEOUT_MS, DurationText.CLI_FORMAT),
        DEFAULT_WAIT_TIMEOUT_MS,
    )
    private val pollMs by durationOption(
        "--poll",
        WaitText.pollHelp(DEFAULT_WAIT_POLL_MS, DurationText.CLI_FORMAT),
        DEFAULT_WAIT_POLL_MS,
    ).validate { millis -> if (millis < SHORTEST_WAIT_POLL_MS) fail(WaitText.pollTooShort(SHORTEST_WAIT_POLL_MS)) }
    private val quietForMs by durationOption(
        "--quiet-for",
        WaitText.quietForHelp(DEFAULT_WAIT_QUIET_FOR_MS, DurationText.CLI_FORMAT),
        DEFAULT_WAIT_QUIET_FOR_MS,
    )
    private val isQuiet by option("--quiet", help = WaitText.QUIET_OPTION_HELP).flag()

    override fun help(context: Context): String = WaitText.HELP

    override fun helpEpilog(context: Context): String = WaitText.EXAMPLE

    override fun run() {
        val condition = requestedCondition()
        val draft = waitDraftOf(condition) { awaited -> Command.Wait(awaited, window, timeoutMs, pollMs, quietForMs) }
        val startMs = environment.clock()
        val outcome = whileShowingProgress(condition) { runner.runIfSupported(options.app, draft) }
        val elapsedMs = environment.clock() - startMs
        when (outcome) {
            is RunOutcome.Failed -> exitWith(waitFailureOf(outcome))
            is RunOutcome.Succeeded -> echo(render(typedAnswerOrExit<CommandResult.Waited>(outcome).result, elapsedMs))
        }
    }

    private fun whileShowingProgress(
        condition: ConditionDraft,
        work: () -> RunOutcome,
    ): RunOutcome {
        if (isQuiet || !environment.isStderrTerminal) return work()
        val line = { elapsedMs: Long -> progressLine(condition, elapsedMs) }
        val progress = WaitProgress(line, ::writeProgress, SystemProgressHost(environment.clock))
        return progress.showWhile(work)
    }

    private fun writeProgress(text: String) {
        echo(text, trailingNewline = false, err = true)
    }

    private fun render(
        result: CommandResult.Waited,
        elapsedMs: Long,
    ): String {
        if (options.json) return waitedJson(result, elapsedMs).toJsonText()
        return waitedText(result.outcome, elapsedMs)
    }

    private fun requestedCondition(): ConditionDraft =
        when (val choice = chooseCondition(conditionFlags(), WAIT_FLAGS)) {
            is ConditionChoice.Chosen -> choice.condition
            is ConditionChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }

    private fun conditionFlags(): ConditionFlags =
        ConditionFlags(selector(), isGone, isChanges, isIdle, checkOptions.values(), mark)

    private fun selector(): ElementSelector = ElementSelector(text, isSubstringMatch, isRegex, tag, role, index)
}
