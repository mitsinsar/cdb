package dev.cdb.cli.launch

import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

internal const val STOP_GRACE_MS = 5_000L

internal class LaunchStopper(
    private val directory: AppDirectory,
) {
    fun stop(started: StartedLaunch) {
        val process = started.process
        val processes = listOf(process.toHandle()) + process.descendants().toList() + launchedProcesses(started)
        val alive = processes.distinctBy(ProcessHandle::pid).filter(ProcessHandle::isAlive)
        alive.forEach(ProcessHandle::destroy)
        awaitExits(alive)
        val survivors = alive.filter(ProcessHandle::isAlive)
        survivors.forEach(ProcessHandle::destroyForcibly)
        awaitExits(survivors)
    }

    private fun launchedProcesses(started: StartedLaunch): List<ProcessHandle> {
        val apps =
            when (val running = readRunningApps(directory)) {
                is RunningApps.Listed -> running.apps.filter { app -> app.launchId == started.launchId }
                is RunningApps.Unreadable -> emptyList()
            }
        return apps.mapNotNull { app -> ProcessHandle.of(app.pid).orElse(null) }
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
