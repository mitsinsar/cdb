package dev.cdb.cli.launch

import dev.cdb.cli.stop.AppStopper
import dev.cdb.cli.stop.StartedProcesses
import dev.cdb.cli.stop.StopMode
import dev.cdb.cli.stop.StopPlan
import dev.cdb.cli.stop.StopResult
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.client.discovery.AppDirectoryException
import dev.cdb.protocol.discovery.PortFile

internal const val STOP_GRACE_MS = 5_000L

internal class LaunchStopper(
    private val directory: AppDirectory,
    private val appStopper: AppStopper,
    private val warn: (String) -> Unit,
) {
    fun leftoversOf(started: StartedLaunch): StartedProcesses {
        val process = started.process
        val launchedApps = launchedAppsOrWarn(started)
        val processes = listOf(process.toHandle()) + process.descendants().toList() + processesOf(launchedApps)
        return StartedProcesses(processes.distinctBy(ProcessHandle::pid).filter(ProcessHandle::isAlive), launchedApps)
    }

    fun stop(leftovers: StartedProcesses): List<StopResult> =
        appStopper.stopStarted(leftovers, StopPlan(StopMode.GRACEFUL_THEN_FORCED, STOP_GRACE_MS))

    private fun processesOf(launchedApps: List<PortFile>): List<ProcessHandle> =
        launchedApps.mapNotNull { app -> ProcessHandle.of(app.pid).orElse(null) }

    private fun launchedAppsOrWarn(started: StartedLaunch): List<PortFile> =
        try {
            readLaunchedApps(directory, started.launchId)
        } catch (error: AppDirectoryException) {
            warn(LaunchText.launchedAppsUnreadable(error.message))
            emptyList()
        }
}
