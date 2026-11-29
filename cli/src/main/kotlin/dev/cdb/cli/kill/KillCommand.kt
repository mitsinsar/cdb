package dev.cdb.cli.kill

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import dev.cdb.cli.AppCommand
import dev.cdb.cli.ExitCode
import dev.cdb.cli.KillText
import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import dev.cdb.cli.duration.durationOption
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.cli.stop.AppStopper
import dev.cdb.cli.stop.StopMode
import dev.cdb.cli.stop.StopPlan
import dev.cdb.cli.stop.StopResult
import dev.cdb.cli.stop.StoppedApp
import dev.cdb.cli.stop.VerifiedApp
import dev.cdb.protocol.discovery.PortFile

internal const val DEFAULT_KILL_TIMEOUT_MS = 5_000L

internal data class KillTools(
    val stopper: AppStopper,
    val findProcess: (Long) -> ProcessHandle?,
    val askInfo: (PortFile) -> ClientResult,
)

internal class KillCommand(
    private val directory: AppDirectory,
    private val tools: KillTools,
) : AppCommand(name = "kill") {
    private val isAll by option("--all", help = KillText.ALL_HELP).flag()
    private val timeoutMs by durationOption(
        "--timeout",
        KillText.timeoutHelp(DEFAULT_KILL_TIMEOUT_MS),
        DEFAULT_KILL_TIMEOUT_MS,
    )
    private val isForced by option("--force", help = KillText.FORCE_HELP).flag()
    private val isNeverForced by option("--no-force", help = KillText.NO_FORCE_HELP).flag()

    override fun help(context: Context): String = KillText.HELP

    override fun helpEpilog(context: Context): String = KillText.EXAMPLE

    override fun run() {
        val plan = StopPlan(stopMode(), timeoutMs)
        val identityCheck = IdentityCheck(tools.findProcess, tools.askInfo)
        val checked = selectedAppsOrExit().map(identityCheck::check)
        removeStalePortFiles(checked)
        val stopped = tools.stopper.stopVerified(verifiedAppsOf(checked), plan)
        removePortFilesOfForced(stopped)
        report(stopped, plan)
        KillPrinter.problems(checked, stopped, plan).forEach(::warn)
        exitWithCode(exitCodeOf(checked, stopped))
    }

    private fun stopMode(): StopMode {
        if (isForced && isNeverForced) throw usageError(KillText.FORCE_WITH_NO_FORCE)
        if (isForced) return StopMode.FORCED_ONLY
        if (isNeverForced) return StopMode.GRACEFUL_ONLY
        return StopMode.GRACEFUL_THEN_FORCED
    }

    private fun selectedAppsOrExit(): List<PortFile> {
        if (isAll && options.app != null) throw usageError(KillText.ALL_WITH_APP)
        val running =
            when (val apps = readRunningApps(directory)) {
                is RunningApps.Listed -> apps.apps
                is RunningApps.Unreadable -> exitWith(appsUnreadable(apps))
            }
        return when (val selection = selectAppsToKill(running, KillQuery(options.app, isAll), directory.home)) {
            is KillSelection.Selected -> selection.apps
            is KillSelection.Failed -> exitWith(selection.failure)
        }
    }

    private fun removeStalePortFiles(checked: List<CheckedApp>) {
        checked.mapNotNull(::stalePortFileOf).forEach(directory::removeStale)
    }

    // The forced app's shutdown hooks did not run, so its agent could not remove its own port file.
    private fun removePortFilesOfForced(stopped: List<StoppedApp>) {
        stopped.filter { app -> app.result == StopResult.Forced }.forEach { app -> directory.removeStale(app.portFile) }
    }

    private fun report(
        stopped: List<StoppedApp>,
        plan: StopPlan,
    ) {
        if (options.json) {
            echo(KillPrinter.json(stopped))
            return
        }
        if (stopped.isNotEmpty()) echo(KillPrinter.text(stopped, plan))
    }

    private fun warn(message: String) {
        echo(message, err = true)
    }

    private fun usageError(problem: String): UsageError = UsageError(problem).apply { context = currentContext }
}

private fun exitWithCode(code: ExitCode) {
    if (code != ExitCode.DONE) throw ProgramResult(code.value)
}

private fun stalePortFileOf(checked: CheckedApp): PortFile? =
    when (checked) {
        is CheckedApp.Stale -> checked.portFile
        is CheckedApp.Gone -> checked.portFile
        is CheckedApp.Verified, is CheckedApp.Unverifiable -> null
    }

private fun verifiedAppsOf(checked: List<CheckedApp>): List<VerifiedApp> =
    checked.filterIsInstance<CheckedApp.Verified>().map { verified -> verified.app }

private fun exitCodeOf(
    checked: List<CheckedApp>,
    stopped: List<StoppedApp>,
): ExitCode {
    if (checked.any { app -> app !is CheckedApp.Verified }) return ExitCode.NO_APP
    if (stopped.any { app -> app.result == StopResult.StillRunning }) return ExitCode.CHECK_FAILED
    return ExitCode.DONE
}
