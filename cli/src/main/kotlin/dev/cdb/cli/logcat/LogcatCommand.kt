package dev.cdb.cli.logcat

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.selection.appsUnreadable
import java.nio.file.Files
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
        val reader = readerFor(sourceOrExit(), timeLeftOf(setup.clock, startMs, chosen.follow?.timeoutMs))
        val sinks = LogcatSinks(printLines = { lines -> echo(lines) }, printNote = ::warn)
        val printer = LogBatchPrinter(LogFilter(chosen.query), LineFormat(options.json, setup.zone), sinks)
        val firstRead = reader.readNew()
        printOrExit(printer.print(firstBatchOrExit(firstRead), chosen.tail))
        val plan = chosen.follow ?: return
        if (firstRead is LogRead.Ended) return
        val follower = LogFollower(reader, setup.clock, setup.pause)
        finish(follower.follow(plan) { read -> printOrExit(printer.print(read, tail = null)) })
    }

    private fun chosenOrUsageError(): LogcatChoice.Chosen =
        when (val choice = chooseLogcat(flags.values())) {
            is LogcatChoice.Chosen -> choice
            is LogcatChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }

    private fun sourceOrExit(): LogSourceChoice {
        val running =
            when (val apps = readRunningApps(directory)) {
                is RunningApps.Listed -> apps.apps
                is RunningApps.Unreadable -> exitWith(appsUnreadable(apps))
            }
        val inputs = SourceInputs(running, setup.records.list(), options.app, directory.home, Files::exists)
        return chooseLogSource(inputs)
    }

    private fun readerFor(
        choice: LogSourceChoice,
        timeLeft: () -> Long?,
    ): LogReader =
        when (choice) {
            is LogSourceChoice.LaunchLog -> {
                LaunchLogReader(choice, setup.isAlive)
            }

            is LogSourceChoice.Agent -> {
                val sender = AgentLogSender(setup.runner, choice.app)
                AgentLogReader(choice.app, sender::send, awaitExitWithin(setup.awaitExit, timeLeft))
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

    private fun printOrExit(outcome: PrintOutcome) {
        if (outcome is PrintOutcome.Failed) exitWith(outcome.failure)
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
