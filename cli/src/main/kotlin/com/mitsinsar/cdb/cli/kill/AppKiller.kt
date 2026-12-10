package com.mitsinsar.cdb.cli.kill

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.cli.selection.NoAppContext
import com.mitsinsar.cdb.cli.selection.appsUnreadable
import com.mitsinsar.cdb.cli.selection.noAppContextOf
import com.mitsinsar.cdb.cli.stop.AppStopper
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.stop.StopResult
import com.mitsinsar.cdb.cli.stop.StoppedApp
import com.mitsinsar.cdb.cli.stop.VerifiedApp
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.readRunningApps
import com.mitsinsar.cdb.protocol.discovery.PortFile

internal const val DEFAULT_KILL_TIMEOUT_MS = 5_000L

internal data class KillTools(
    val stopper: AppStopper,
    val findProcess: (Long) -> ProcessHandle?,
    val askInfo: (PortFile) -> ClientResult,
    val diagnoseNoApp: DiagnoseNoApp,
)

internal data class KillReport(
    val checked: List<CheckedApp>,
    val stopped: List<StoppedApp>,
    val plan: StopPlan,
)

internal sealed interface KillOutcome {
    data class Done(
        val report: KillReport,
    ) : KillOutcome

    data class Failed(
        val failure: CommandFailure,
    ) : KillOutcome
}

internal class AppKiller(
    private val directory: AppDirectory,
    private val tools: KillTools,
) {
    fun kill(
        query: KillQuery,
        plan: StopPlan,
    ): KillOutcome =
        when (val selection = selectApps(query)) {
            is KillSelection.Selected -> KillOutcome.Done(stop(selection.apps, plan))
            is KillSelection.Failed -> KillOutcome.Failed(selection.failure)
        }

    private fun selectApps(query: KillQuery): KillSelection =
        when (val apps = readRunningApps(directory)) {
            is RunningApps.Listed -> selectAppsToKill(apps.apps, query, noAppContextIn(apps))
            is RunningApps.Unreadable -> KillSelection.Failed(appsUnreadable(apps))
        }

    private fun noAppContextIn(running: RunningApps.Listed): NoAppContext =
        noAppContextOf(directory, running, tools.diagnoseNoApp)

    fun stop(
        apps: List<PortFile>,
        plan: StopPlan,
    ): KillReport {
        val identityCheck = IdentityCheck(tools.findProcess, tools.askInfo)
        val checked = apps.map(identityCheck::check)
        checked.mapNotNull(::stalePortFileOf).forEach(directory::removeStale)
        val verified = verifiedAppsOf(checked)
        val chosenPlan = planFor(verified.map(VerifiedApp::process), plan)
        val stopped = tools.stopper.stopVerified(verified, chosenPlan)
        return KillReport(checked, stopped, chosenPlan)
    }
}

internal fun KillReport.exitCode(): ExitCode {
    if (checked.any { app -> app !is CheckedApp.Verified }) return ExitCode.NO_APP
    if (stopped.any { app -> app.result == StopResult.StillRunning }) return ExitCode.CHECK_FAILED
    return ExitCode.DONE
}

private fun stalePortFileOf(checked: CheckedApp): PortFile? =
    when (checked) {
        is CheckedApp.Stale -> checked.portFile
        is CheckedApp.Gone -> checked.portFile
        is CheckedApp.Verified, is CheckedApp.Unverifiable -> null
    }

private fun verifiedAppsOf(checked: List<CheckedApp>): List<VerifiedApp> =
    checked.filterIsInstance<CheckedApp.Verified>().map { verified -> verified.app }
