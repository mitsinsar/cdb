package dev.cdb.cli.launch

import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response

internal const val READINESS_POLL_MS = 100L

internal class ReadinessWatch(
    private val directory: AppDirectory,
    private val askInfo: (PortFile) -> ClientResult,
    private val pause: (Long) -> Unit,
) {
    fun await(
        started: StartedLaunch,
        readiness: LaunchReadiness,
        onNewStage: (LaunchStage) -> Unit,
    ): ReadinessState.Settled {
        val stageReports = StageReports(onNewStage)
        while (true) {
            when (val state = readiness.check(observe(started, readiness.until))) {
                is ReadinessState.Settled -> return state
                is ReadinessState.WaitingFor -> stageReports.report(state.stage)
            }
            pause(READINESS_POLL_MS)
        }
    }

    private fun observe(
        started: StartedLaunch,
        until: Until,
    ): ReadinessObservation {
        val exitCode = exitCodeOf(started.process)
        val apps = readLaunchedApps(directory, started.launchId)
        return ReadinessObservation(exitCode, apps.map { app -> LaunchedJvm(app, infoFor(app, until)) })
    }

    private fun infoFor(
        app: PortFile,
        until: Until,
    ): CommandResult.InfoResult? {
        if (until == Until.AGENT) return null
        val answer = askInfo(app) as? ClientResult.Answered ?: return null
        val success = answer.outcome as? Response.Outcome.Success ?: return null
        return success.result as? CommandResult.InfoResult
    }
}

private class StageReports(
    private val onNewStage: (LaunchStage) -> Unit,
) {
    private var reportedStage: LaunchStage? = null

    fun report(stage: LaunchStage) {
        if (stage == reportedStage) return
        reportedStage = stage
        onNewStage(stage)
    }
}

internal data class StartedLaunch(
    val process: Process,
    val launchId: String,
)

internal fun readLaunchedApps(
    directory: AppDirectory,
    launchId: String,
): List<PortFile> = directory.readLiveApps().filter { app -> app.launchId == launchId }

private fun exitCodeOf(process: Process): Int? = if (process.isAlive) null else process.exitValue()
