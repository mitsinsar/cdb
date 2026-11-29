package dev.cdb.cli.launch

import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.AppDirectoryException
import dev.cdb.cli.kill.AppStopper
import dev.cdb.cli.kill.StopMode
import dev.cdb.cli.kill.StopPlan
import dev.cdb.cli.kill.StopResult
import dev.cdb.protocol.discovery.PortFile

internal const val STOP_GRACE_MS = 5_000L

internal class LaunchStopper(
    private val directory: AppDirectory,
    private val appStopper: AppStopper,
    private val warn: (String) -> Unit,
) {
    fun leftoversOf(started: StartedLaunch): List<ProcessHandle> {
        val process = started.process
        val processes = listOf(process.toHandle()) + process.descendants().toList() + launchedProcesses(started)
        return processes.distinctBy(ProcessHandle::pid).filter(ProcessHandle::isAlive)
    }

    fun stop(processes: List<ProcessHandle>): List<StopResult> =
        appStopper.stopStarted(processes, StopPlan(StopMode.GRACEFUL_THEN_FORCED, STOP_GRACE_MS))

    private fun launchedProcesses(started: StartedLaunch): List<ProcessHandle> =
        launchedAppsOrWarn(started).mapNotNull { app -> ProcessHandle.of(app.pid).orElse(null) }

    private fun launchedAppsOrWarn(started: StartedLaunch): List<PortFile> =
        try {
            readLaunchedApps(directory, started.launchId)
        } catch (error: AppDirectoryException) {
            warn(LaunchText.launchedAppsUnreadable(error.message))
            emptyList()
        }
}
