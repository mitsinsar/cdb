package dev.cdb.cli.restart

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.KillText
import dev.cdb.cli.kill.CheckedApp
import dev.cdb.cli.labelOf
import dev.cdb.cli.stop.StopMode
import dev.cdb.cli.stop.StopPlan
import dev.cdb.cli.stop.StopResult
import dev.cdb.cli.stop.StoppedApp
import dev.cdb.cli.stop.VerifiedApp
import dev.cdb.protocol.discovery.PortFile

internal sealed interface StopReport {
    data class Stopped(
        val how: PreviousStop,
        val previousPid: Long,
    ) : StopReport

    data class NotStopped(
        val failure: CommandFailure,
    ) : StopReport
}

internal class RestartStopper(
    private val identityCheck: (PortFile) -> CheckedApp,
    private val stopApps: (List<VerifiedApp>, StopPlan) -> List<StoppedApp>,
) {
    fun stop(
        target: RestartTarget.Running,
        settings: RestartSettings,
    ): StopReport {
        val checked = target.sameLaunch.map(identityCheck)
        val unverifiable = checked.filterIsInstance<CheckedApp.Unverifiable>().firstOrNull()
        if (unverifiable != null) return notStopped(unverifiableText(unverifiable.portFile))
        val verified = checked.filterIsInstance<CheckedApp.Verified>().map(CheckedApp.Verified::app)
        val stopped = stopApps(verified, StopPlan(StopMode.GRACEFUL_THEN_FORCED, settings.stopTimeoutMs))
        if (stopped.any { app -> app.result == StopResult.StillRunning }) {
            return notStopped(RestartText.didNotStop(labelOf(target.app)))
        }
        return StopReport.Stopped(howStopped(target.app, stopped), target.app.pid)
    }
}

private fun howStopped(
    app: PortFile,
    stopped: List<StoppedApp>,
): PreviousStop =
    when (stopped.firstOrNull { stoppedApp -> stoppedApp.portFile.pid == app.pid }?.result) {
        StopResult.Graceful -> PreviousStop.GRACEFUL
        StopResult.Forced -> PreviousStop.FORCED
        StopResult.StillRunning, null -> PreviousStop.NOT_RUNNING
    }

private fun unverifiableText(app: PortFile): String = KillText.unverifiable(labelOf(app), app.pid)

private fun notStopped(message: String): StopReport =
    StopReport.NotStopped(CommandFailure(ExitCode.CHECK_FAILED, message))
