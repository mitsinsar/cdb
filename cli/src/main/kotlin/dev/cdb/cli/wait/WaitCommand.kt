package dev.cdb.cli.wait

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.validate
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.RunOutcome
import dev.cdb.cli.WaitText
import dev.cdb.cli.duration.durationOption
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.SHORTEST_WAIT_POLL_MS
import dev.cdb.protocol.request.WaitCondition
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult

internal const val DEFAULT_WAIT_TIMEOUT_MS = 10_000L
internal const val DEFAULT_WAIT_POLL_MS = 100L
internal const val DEFAULT_WAIT_QUIET_FOR_MS = 300L

internal data class WaitEnvironment(
    val clock: () -> Long,
    val isStderrTerminal: Boolean,
)

internal class WaitCommand(
    private val runner: CommandRunner,
    private val environment: WaitEnvironment,
) : AppCommand(name = "wait") {
    private val text by argument(help = WaitText.TEXT_HELP).optional()
    private val isSubstringMatch by option(
        WAIT_FLAGS.selector.contains,
        help = SelectorText.CONTAINS_OPTION_HELP,
    ).flag()
    private val tag by option(WAIT_FLAGS.selector.tag, help = WaitText.TAG_OPTION_HELP)
    private val index by option(WAIT_FLAGS.selector.index, help = WaitText.INDEX_OPTION_HELP).int().restrictTo(min = 0)
    private val isGone by option(WAIT_FLAGS.gone, help = WaitText.GONE_OPTION_HELP).flag()
    private val isChanges by option(WAIT_FLAGS.changes, help = WaitText.CHANGES_OPTION_HELP).flag()
    private val isIdle by option(WAIT_FLAGS.idle, help = WaitText.IDLE_OPTION_HELP).flag()
    private val window by windowOption()
    private val timeoutMs by durationOption(
        "--timeout",
        WaitText.timeoutHelp(DEFAULT_WAIT_TIMEOUT_MS),
        DEFAULT_WAIT_TIMEOUT_MS,
    )
    private val pollMs by durationOption("--poll", WaitText.pollHelp(DEFAULT_WAIT_POLL_MS), DEFAULT_WAIT_POLL_MS)
        .validate { millis -> if (millis < SHORTEST_WAIT_POLL_MS) fail(WaitText.pollTooShort(SHORTEST_WAIT_POLL_MS)) }
    private val quietForMs by durationOption(
        "--quiet-for",
        WaitText.quietForHelp(DEFAULT_WAIT_QUIET_FOR_MS),
        DEFAULT_WAIT_QUIET_FOR_MS,
    )
    private val isQuiet by option("--quiet", help = WaitText.QUIET_OPTION_HELP).flag()

    override fun help(context: Context): String = WaitText.HELP

    override fun helpEpilog(context: Context): String = WaitText.EXAMPLE

    override fun run() {
        val wait = Command.Wait(requestedCondition(), window, timeoutMs, pollMs, quietForMs)
        val startMs = environment.clock()
        val outcome = whileShowingProgress(wait) { runner.runIfSupported(options.app, wait) }
        val elapsedMs = environment.clock() - startMs
        when (outcome) {
            is RunOutcome.Failed -> exitWith(failureOf(outcome, wait))
            is RunOutcome.Succeeded -> echo(render(typedAnswerOrExit<CommandResult.Waited>(outcome).result, elapsedMs))
        }
    }

    private fun whileShowingProgress(
        wait: Command.Wait,
        work: () -> RunOutcome,
    ): RunOutcome {
        if (isQuiet || !environment.isStderrTerminal) return work()
        val line = { elapsedMs: Long -> progressLine(wait, elapsedMs) }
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
        if (options.json) return waitedJson(result, elapsedMs)
        return waitedText(result.outcome, elapsedMs)
    }

    private fun failureOf(
        outcome: RunOutcome.Failed,
        wait: Command.Wait,
    ): CommandFailure {
        val refusal = outcome.refusal ?: return outcome.failure
        val timeout = refusal.error as? AgentError.Timeout ?: return outcome.failure
        if (!timeout.isWaitExpired) return outcome.failure
        val appLabel = CliText.appLabel(refusal.app.name, refusal.app.pid)
        return CommandFailure(ExitCode.CHECK_FAILED, gaveUpText(wait, appLabel, timeout))
    }

    private fun requestedCondition(): WaitCondition =
        when (val choice = chooseCondition(conditionFlags(), WAIT_FLAGS)) {
            is ConditionChoice.Chosen -> choice.condition
            is ConditionChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }

    private fun conditionFlags(): ConditionFlags = ConditionFlags(selector(), isGone, isChanges, isIdle)

    private fun selector(): ElementSelector = ElementSelector(text, isSubstringMatch, tag, index)
}
