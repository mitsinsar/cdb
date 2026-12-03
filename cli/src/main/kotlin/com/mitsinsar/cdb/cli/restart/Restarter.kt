package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.environment.GivenEnvironment
import com.mitsinsar.cdb.cli.kill.CheckedApp
import com.mitsinsar.cdb.cli.launch.LaunchContext
import com.mitsinsar.cdb.cli.launch.LaunchPrinter
import com.mitsinsar.cdb.cli.launch.LaunchResult
import com.mitsinsar.cdb.cli.launch.LaunchSettings
import com.mitsinsar.cdb.cli.launch.LaunchSpec
import com.mitsinsar.cdb.cli.launch.LaunchTargetNames
import com.mitsinsar.cdb.cli.launch.defaultLaunchTimeoutMs
import com.mitsinsar.cdb.cli.launch.recordLaunch
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.stop.StoppedApp
import com.mitsinsar.cdb.cli.stop.VerifiedApp
import com.mitsinsar.cdb.protocol.discovery.PortFile

internal data class RestartSettings(
    val env: Map<String, String>,
    val stopTimeoutMs: Long,
    val timeoutMs: Long?,
    val isKeptOnFailure: Boolean,
    val environment: GivenEnvironment,
    val names: LaunchTargetNames,
)

internal data class RestartTools(
    val identityCheck: (PortFile) -> CheckedApp,
    val stop: (List<VerifiedApp>, StopPlan) -> List<StoppedApp>,
    val launch: (LaunchSpec, LaunchSettings) -> LaunchResult,
    val store: LaunchRecordStore,
    val contextFor: (LaunchRecord) -> LaunchContext,
    val warn: (String) -> Unit,
)

internal class Restarter(
    private val tools: RestartTools,
) {
    private val stopper = RestartStopper(tools.identityCheck, tools.stop)

    fun restart(
        target: RestartTarget,
        settings: RestartSettings,
    ): RestartOutcome =
        when (target) {
            is RestartTarget.Running -> restartRecorded(target.record, settings) { stopper.stop(target, settings) }
            is RestartTarget.Stopped -> restartRecorded(target.record, settings) { notRunning(target.record) }
            is RestartTarget.Refused -> RestartOutcome.Failed(target.failure)
            is RestartTarget.NotFound -> RestartOutcome.Failed(target.failure)
        }

    private fun restartRecorded(
        record: LaunchRecord,
        settings: RestartSettings,
        stop: () -> StopReport,
    ): RestartOutcome {
        val prepared =
            when (val preparation = prepareLaunch(record, settings, tools.contextFor(record))) {
                is PreparedLaunch.Ready -> preparation
                is PreparedLaunch.Refused -> return RestartOutcome.Failed(preparation.failure)
            }
        val stopped =
            when (val report = stop()) {
                is StopReport.Stopped -> report
                is StopReport.NotStopped -> return RestartOutcome.Failed(report.failure)
            }
        return launchAgain(Replay(record, prepared, stopped), settings)
    }

    private fun launchAgain(
        replay: Replay,
        settings: RestartSettings,
    ): RestartOutcome {
        val inputs = replay.prepared.inputs
        replay.prepared.warnings.forEach(tools.warn)
        val timeoutMs = timeoutMsOf(replay, settings)
        val launchSettings =
            LaunchSettings(inputs.until, timeoutMs, isAttached = false, inputs.log, settings.isKeptOnFailure)
        return when (val result = tools.launch(replay.prepared.spec, launchSettings)) {
            is LaunchResult.Failed -> RestartOutcome.Failed(result.failure)
            is LaunchResult.Ready -> restarted(replay, result)
        }
    }

    private fun restarted(
        replay: Replay,
        ready: LaunchResult.Ready,
    ): RestartOutcome {
        LaunchPrinter.otherApps(ready)?.let(tools.warn)
        replaceRecord(replay, ready)
        return RestartOutcome.Restarted(ready.app, replay.stopped.previousPid, replay.stopped.how)
    }

    private fun replaceRecord(
        replay: Replay,
        ready: LaunchResult.Ready,
    ) {
        val oldLaunchId = replay.record.launchId
        val problem = recordLaunch(tools.store, replay.prepared.inputs, ready.app)
        if (problem == null) {
            tools.store.delete(oldLaunchId)
            return
        }
        tools.warn("$problem ${RestartText.keptOldRecord(oldLaunchId)}")
    }
}

private data class Replay(
    val record: LaunchRecord,
    val prepared: PreparedLaunch.Ready,
    val stopped: StopReport.Stopped,
)

private fun timeoutMsOf(
    replay: Replay,
    settings: RestartSettings,
): Long = settings.timeoutMs ?: defaultLaunchTimeoutMs(replay.prepared.spec.target)

private fun notRunning(record: LaunchRecord): StopReport = StopReport.Stopped(PreviousStop.NOT_RUNNING, record.pid)
