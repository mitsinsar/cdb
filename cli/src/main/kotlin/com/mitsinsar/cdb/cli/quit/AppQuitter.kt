package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.cli.kill.CheckedApp
import com.mitsinsar.cdb.cli.kill.KillReport
import com.mitsinsar.cdb.cli.kill.exitCode
import com.mitsinsar.cdb.cli.unexpectedResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal data class QuitTools(
    val runner: CommandRunner,
    val awaitExit: (Long, Long) -> Boolean,
    val clock: () -> Long,
    val removeStale: (PortFile) -> Unit,
    val isPortFilePresent: (PortFile) -> Boolean,
    val reportWaiting: (PortFile) -> Unit,
    val stop: (PortFile) -> KillReport,
)

internal class AppQuitter(
    private val tools: QuitTools,
) {
    fun quit(
        appQuery: String?,
        timeoutMs: Long,
    ): QuitOutcome =
        when (val outcome = tools.runner.runIfSupported(appQuery, Command.Quit)) {
            is RunOutcome.Succeeded -> answered(outcome, timeoutMs)
            is RunOutcome.Failed -> unanswered(outcome, timeoutMs)
        }

    fun quitForced(
        appQuery: String?,
        timeoutMs: Long,
    ): QuitOutcome =
        when (val outcome = quit(appQuery, timeoutMs)) {
            is QuitOutcome.KeptRunning -> stopSurvivor(outcome.app, outcome.closedWindows)
            is QuitOutcome.StillRunning -> stopLate(outcome)
            else -> outcome
        }

    private fun stopLate(late: QuitOutcome.StillRunning): QuitOutcome {
        val stopped = stopSurvivor(late.app, late.closedWindows)
        if (stopped !is QuitOutcome.Forced) return stopped
        return QuitOutcome.ForcedAtTimeout(late.app, late.timeoutMs, late.closedWindows)
    }

    private fun stopSurvivor(
        app: PortFile,
        closedWindows: Int?,
    ): QuitOutcome {
        val report = tools.stop(app)
        if (report.hasExitedBeforeStop()) return QuitOutcome.Quit(app, closedWindows)
        if (report.exitCode() != ExitCode.DONE) return QuitOutcome.Failed(QuitPrinter.stopFailure(report))
        return QuitOutcome.Forced(app, closedWindows)
    }

    private fun answered(
        outcome: RunOutcome.Succeeded,
        timeoutMs: Long,
    ): QuitOutcome {
        val requested = outcome.result as? CommandResult.QuitRequested
        if (requested == null) return QuitOutcome.Failed(unexpectedResult(outcome.app))
        if (requested.closedWindows == 0) return QuitOutcome.NoWindow(outcome.app)
        return awaitQuit(QuitOutcome.Quit(outcome.app, requested.closedWindows), timeoutMs)
    }

    private fun unanswered(
        outcome: RunOutcome.Failed,
        timeoutMs: Long,
    ): QuitOutcome {
        val lost = outcome.lostAnswer?.takeIf { lostAnswer -> lostAnswer.command == Command.Quit }
        if (lost == null) return QuitOutcome.Failed(outcome.failure)
        return awaitQuit(QuitOutcome.Quit(lost.app, closedWindows = null), timeoutMs)
    }

    private fun awaitQuit(
        asked: QuitOutcome.Quit,
        timeoutMs: Long,
    ): QuitOutcome {
        tools.reportWaiting(asked.app)
        return when (QuitWatcher(tools).watch(asked.app, timeoutMs)) {
            QuitWatchEnd.EXITED -> exited(asked)
            QuitWatchEnd.KEPT_RUNNING -> QuitOutcome.KeptRunning(asked.app, asked.closedWindows)
            QuitWatchEnd.TIMED_OUT -> QuitOutcome.StillRunning(asked.app, timeoutMs, asked.closedWindows)
        }
    }

    private fun exited(asked: QuitOutcome.Quit): QuitOutcome {
        if (tools.isPortFilePresent(asked.app)) tools.removeStale(asked.app)
        return asked
    }
}

private fun KillReport.hasExitedBeforeStop(): Boolean =
    stopped.isEmpty() && checked.all { app -> app is CheckedApp.Gone || app is CheckedApp.Stale }
