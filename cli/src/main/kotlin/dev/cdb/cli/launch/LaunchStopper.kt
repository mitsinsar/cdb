package dev.cdb.cli.launch

import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.AppDirectoryException
import dev.cdb.protocol.discovery.PortFile
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

internal const val STOP_GRACE_MS = 5_000L

internal class LaunchStopper(
    private val directory: AppDirectory,
    private val warn: (String) -> Unit,
) {
    fun leftoversOf(started: StartedLaunch): List<ProcessHandle> {
        val process = started.process
        val processes = listOf(process.toHandle()) + process.descendants().toList() + launchedProcesses(started)
        return processes.distinctBy(ProcessHandle::pid).filter(ProcessHandle::isAlive)
    }

    fun stop(processes: List<ProcessHandle>) {
        val alive = processes.filter(ProcessHandle::isAlive)
        alive.forEach(ProcessHandle::destroy)
        awaitExits(alive)
        val survivors = alive.filter(ProcessHandle::isAlive)
        survivors.forEach(ProcessHandle::destroyForcibly)
        awaitExits(survivors)
    }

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

private fun awaitExits(processes: List<ProcessHandle>) {
    val deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(STOP_GRACE_MS)
    processes.forEach { process -> awaitExit(process, deadlineNanos) }
}

private fun awaitExit(
    process: ProcessHandle,
    deadlineNanos: Long,
) {
    val remainingNanos = deadlineNanos - System.nanoTime()
    if (remainingNanos <= 0) return
    try {
        process.onExit().get(remainingNanos, TimeUnit.NANOSECONDS)
    } catch (ignoredStillRunning: TimeoutException) {
        return
    }
}
