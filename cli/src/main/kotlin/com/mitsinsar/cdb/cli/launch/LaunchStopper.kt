package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.stop.AppStopper
import com.mitsinsar.cdb.cli.stop.StartedProcesses
import com.mitsinsar.cdb.cli.stop.StopMode
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.stop.StopResult
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.AppDirectoryException
import com.mitsinsar.cdb.protocol.discovery.PortFile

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
