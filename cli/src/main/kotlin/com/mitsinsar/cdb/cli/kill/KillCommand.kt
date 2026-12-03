package com.mitsinsar.cdb.cli.kill

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.KillText
import com.mitsinsar.cdb.cli.duration.optionalDurationOption
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.protocol.json.toJsonText

internal class KillCommand(
    directory: AppDirectory,
    tools: KillTools,
) : AppCommand(name = "kill") {
    private val killer = AppKiller(directory, tools)
    private val isAll by option(KILL_FLAGS.all, help = KillText.ALL_HELP).flag()
    private val givenTimeoutMs by optionalDurationOption(
        KILL_FLAGS.timeout,
        KillText.timeoutHelp(DEFAULT_KILL_TIMEOUT_MS, DurationText.CLI_FORMAT),
    )
    private val isForced by option(KILL_FLAGS.force, help = KillText.FORCE_HELP).flag()
    private val isNeverForced by option(KILL_FLAGS.noForce, help = KillText.NO_FORCE_HELP).flag()

    override fun help(context: Context): String = KillText.HELP

    override fun helpEpilog(context: Context): String = KillText.EXAMPLE

    override fun run() {
        val report = reportOrExit(planOrUsageError())
        print(report)
        KillPrinter.problems(report.checked, report.stopped, report.plan).forEach(::warn)
        exitWithCode(report.exitCode())
    }

    private fun planOrUsageError(): StopPlan {
        val flags = KillFlags(options.app, isAll, givenTimeoutMs, isForced, isNeverForced)
        return when (val choice = chooseStopPlan(flags, KILL_FLAGS)) {
            is StopPlanChoice.Chosen -> choice.plan
            is StopPlanChoice.Invalid -> throw usageError(choice.problem)
        }
    }

    private fun reportOrExit(plan: StopPlan): KillReport =
        when (val outcome = killer.kill(KillQuery(options.app, isAll), plan)) {
            is KillOutcome.Done -> outcome.report
            is KillOutcome.Failed -> exitWith(outcome.failure)
        }

    private fun print(report: KillReport) {
        if (options.json) {
            echo(KillPrinter.json(report.stopped).toJsonText())
            return
        }
        if (report.stopped.isNotEmpty()) echo(KillPrinter.text(report.stopped, report.plan))
    }

    private fun warn(message: String) {
        echo(message, err = true)
    }

    private fun usageError(problem: String): UsageError = UsageError(problem).apply { context = currentContext }
}

private fun exitWithCode(code: ExitCode) {
    if (code != ExitCode.DONE) throw ProgramResult(code.value)
}
