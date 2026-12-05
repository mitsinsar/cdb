package com.mitsinsar.cdb.cli.logcat

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.launchrecord.LaunchLookup
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.client.discovery.AppDirectory
import java.time.ZoneId

internal data class LogcatSetup(
    val runner: CommandRunner,
    val records: LaunchRecordStore,
    val isAlive: (Long) -> Boolean,
    val awaitExit: (Long, Long) -> Boolean,
    val clock: () -> Long,
    val pause: (Long) -> Unit,
    val zone: ZoneId,
    val diagnoseNoApp: DiagnoseNoApp,
)

private data class OpenedLog(
    val reader: LogReader,
    val appLabel: String,
)

private fun subjectOf(
    chosen: LogcatChoice.Chosen,
    log: OpenedLog,
): ExpectationSubject = ExpectationSubject(log.appLabel, describeFilters(chosen.query, LOGCAT_FLAGS))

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
        val source = logSourceFor(LaunchLookup(directory, setup.records, setup.diagnoseNoApp), options.app)
        val log = openedLogFor(source, timeLeftOf(setup.clock, startMs, chosen.follow?.timeoutMs))
        val check = ExpectationCheck(chosen.expectation, subjectOf(chosen, log))
        val printer = printerFor(chosen)
        val firstRead = log.reader.readNew()
        val firstLineCount = printedOrExit(printer.print(firstBatchOrExit(firstRead), chosen.tail))
        val plan = chosen.follow
        if (plan == null || isDecided(check.expectation, firstLineCount)) {
            return exitIfFailed(firstBatchFailure(check, firstLineCount))
        }
        if (firstRead is LogRead.Ended) return exitIfFailed(followFailure(check, FollowEnd.AppExited(emptyList())))
        val follower = LogFollower(log.reader, setup.clock, setup.pause)
        val emit = { read: LogRead.Lines -> printedOrExit(printer.printFollowed(read, check.expectation)) }
        val end = follower.follow(plan, emit) { lineCount -> isDecided(check.expectation, lineCount) }
        exitNotesOf(end).forEach(::warn)
        exitIfFailed(followFailure(check, end))
    }

    private fun printerFor(chosen: LogcatChoice.Chosen): LogBatchPrinter {
        val sinks = LogcatSinks(printLines = { lines -> echo(lines) }, printNote = ::warn)
        return LogBatchPrinter(LogFilter(chosen.query), LineFormat(options.json, setup.zone), sinks)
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

    private fun exitIfFailed(failure: CommandFailure?) {
        if (failure != null) exitWith(failure)
    }

    private fun warn(message: String) {
        echo(message, err = true)
    }
}
