package dev.cdb.cli.logcat

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.client.discovery.AppDirectory
import java.time.ZoneId

internal data class LogcatSetup(
    val runner: CommandRunner,
    val records: LaunchRecordStore,
    val isAlive: (Long) -> Boolean,
    val awaitExit: (Long, Long) -> Boolean,
    val clock: () -> Long,
    val pause: (Long) -> Unit,
    val zone: ZoneId,
)

private data class OpenedLog(
    val reader: LogReader,
    val appLabel: String,
)

internal class LogcatCommand(
    private val directory: AppDirectory,
    private val setup: LogcatSetup,
) : AppCommand(name = "logcat", appHelp = LogcatText.APP_HELP) {
    private val flags by LogcatFlags()

    override fun help(context: Context): String = LogcatText.HELP

    override fun helpEpilog(context: Context): String = LogcatText.EXAMPLE

    override fun run() {
        val startMs = setup.clock()
        val chosen = chosenOrUsageError()
        val source = logSourceFor(directory, setup.records, options.app)
        val log = openedLogFor(source, timeLeftOf(setup.clock, startMs, chosen.follow?.timeoutMs))
        val sinks = LogcatSinks(printLines = { lines -> echo(lines) }, printNote = ::warn)
        val printer = LogBatchPrinter(LogFilter(chosen.query), LineFormat(options.json, setup.zone), sinks)
        val firstRead = log.reader.readNew()
        val firstLineCount = printedOrExit(printer.print(firstBatchOrExit(firstRead), chosen.tail))
        val plan = chosen.follow
        if (plan == null) return judgeOrExit(chosen, firstLineCount, log.appLabel)
        if (firstRead is LogRead.Ended) return
        val follower = LogFollower(log.reader, setup.clock, setup.pause)
        finish(follower.follow(plan) { read -> printedOrExit(printer.print(read, tail = null)) })
    }

    private fun chosenOrUsageError(): LogcatChoice.Chosen =
        when (val choice = chooseLogcat(flags.values())) {
            is LogcatChoice.Chosen -> choice
            is LogcatChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }

    private fun openedLogFor(
        choice: LogSourceChoice,
        timeLeft: () -> Long?,
    ): OpenedLog =
        when (choice) {
            is LogSourceChoice.LaunchLog -> {
                OpenedLog(LaunchLogReader(choice, setup.isAlive), appLabelOf(choice))
            }

            is LogSourceChoice.Agent -> {
                val sender = AgentLogSender(setup.runner, choice.app)
                val reader = AgentLogReader(choice.app, sender::send, awaitExitWithin(setup.awaitExit, timeLeft))
                OpenedLog(reader, CliText.appLabel(choice.app.name, choice.app.pid))
            }

            is LogSourceChoice.Failed -> {
                exitWith(choice.failure)
            }
        }

    private fun firstBatchOrExit(read: LogRead): LogRead.Lines =
        when (read) {
            is LogRead.Lines -> read
            is LogRead.Ended -> LogRead.Lines(read.lines, read.notes)
            is LogRead.Failed -> exitWith(read.failure)
        }

    private fun printedOrExit(outcome: PrintOutcome): Int =
        when (outcome) {
            is PrintOutcome.Printed -> outcome.lineCount
            is PrintOutcome.Failed -> exitWith(outcome.failure)
        }

    private fun judgeOrExit(
        chosen: LogcatChoice.Chosen,
        matchedLineCount: Int,
        appLabel: String,
    ) {
        val verdict = judge(chosen.expectation, matchedLineCount)
        if (verdict !is ExpectationVerdict.Missed) return
        val subject = ExpectationSubject(appLabel, describeFilters(chosen.query, LOGCAT_FLAGS))
        exitWith(CommandFailure(ExitCode.CHECK_FAILED, missedText(verdict, subject)))
    }

    private fun finish(end: FollowEnd) {
        when (end) {
            FollowEnd.TimedOut -> Unit
            is FollowEnd.AppExited -> end.notes.forEach(::warn)
            is FollowEnd.Failed -> exitWith(end.failure)
        }
    }

    private fun warn(message: String) {
        echo(message, err = true)
    }
}
