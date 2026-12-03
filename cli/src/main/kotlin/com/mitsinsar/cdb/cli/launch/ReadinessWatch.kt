package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.connection.REQUEST_TIMEOUT_MS
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response

internal const val READINESS_POLL_MS = 100L

internal class ReadinessWatch(
    private val directory: AppDirectory,
    private val askInfo: (PortFile, Long) -> ClientResult,
    private val pause: (Long) -> Unit,
) {
    fun await(
        started: StartedLaunch,
        readiness: LaunchReadiness,
        onNewStage: (LaunchStage) -> Unit,
    ): ReadinessState.Settled {
        val stageReports = StageReports(onNewStage)
        while (true) {
            when (val state = readiness.check(observe(started, readiness))) {
                is ReadinessState.Settled -> return state
                is ReadinessState.WaitingFor -> stageReports.report(state.stage)
            }
            pause(READINESS_POLL_MS)
        }
    }

    private fun observe(
        started: StartedLaunch,
        readiness: LaunchReadiness,
    ): ReadinessObservation {
        val exitCode = exitCodeOf(started.process)
        val apps = readLaunchedApps(directory, started.launchId)
        return ReadinessObservation(exitCode, apps.map { app -> LaunchedJvm(app, infoFor(app, readiness)) })
    }

    private fun infoFor(
        app: PortFile,
        readiness: LaunchReadiness,
    ): CommandResult.InfoResult? {
        if (readiness.until == Until.AGENT) return null
        val remainingMs = readiness.remainingMs()
        if (remainingMs <= 0) return null
        val answer = askInfo(app, minOf(remainingMs, REQUEST_TIMEOUT_MS)) as? ClientResult.Answered ?: return null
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
