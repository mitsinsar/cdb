package com.mitsinsar.cdb.cli.stop

import com.mitsinsar.cdb.protocol.discovery.PortFile
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

internal const val FORCED_EXIT_GRACE_MS = 5_000L

internal enum class StopMode { GRACEFUL_THEN_FORCED, GRACEFUL_ONLY, FORCED_ONLY }

internal data class StopPlan(
    val mode: StopMode,
    val graceMs: Long,
)

internal sealed interface StopResult {
    data object Graceful : StopResult

    data object Forced : StopResult

    data object StillRunning : StopResult
}

internal data class VerifiedApp(
    val portFile: PortFile,
    val process: ProcessHandle,
)

internal data class StoppedApp(
    val portFile: PortFile,
    val result: StopResult,
)

internal data class StartedProcesses(
    val processes: List<ProcessHandle>,
    val portFiles: List<PortFile>,
)

internal class AppStopper(
    private val clock: () -> Long,
    private val removePortFile: (PortFile) -> Unit,
) {
    fun stopVerified(
        apps: List<VerifiedApp>,
        plan: StopPlan,
    ): List<StoppedApp> {
        val results = stop(apps.map(VerifiedApp::process), plan)
        removePortFilesOfForced(apps.map(VerifiedApp::portFile), results)
        return apps.map { app -> StoppedApp(app.portFile, results.getValue(app.process.pid())) }
    }

    fun stopStarted(
        started: StartedProcesses,
        plan: StopPlan,
    ): List<StopResult> {
        val results = stop(started.processes, plan)
        removePortFilesOfForced(started.portFiles, results)
        return started.processes.map { process -> results.getValue(process.pid()) }
    }

    // A forced app's shutdown hooks do not run, so its agent could not remove its own port file.
    private fun removePortFilesOfForced(
        portFiles: List<PortFile>,
        results: Map<Long, StopResult>,
    ) {
        portFiles.filter { portFile -> results[portFile.pid] == StopResult.Forced }.forEach(removePortFile)
    }

    private fun stop(
        processes: List<ProcessHandle>,
        plan: StopPlan,
    ): Map<Long, StopResult> {
        if (plan.mode == StopMode.FORCED_ONLY) return force(processes)
        val asked = askToStop(processes, plan.graceMs)
        if (plan.mode == StopMode.GRACEFUL_ONLY) return asked
        val survivors = processes.filter { process -> asked[process.pid()] == StopResult.StillRunning }
        return asked + force(survivors)
    }

    private fun askToStop(
        processes: List<ProcessHandle>,
        graceMs: Long,
    ): Map<Long, StopResult> {
        // On Windows a process cannot be asked to quit: destroy() terminates it as destroyForcibly() does.
        val askable = processes.filter(ProcessHandle::supportsNormalTermination)
        askable.forEach(ProcessHandle::destroy)
        awaitExits(askable, graceMs)
        return resultsOf(processes, StopResult.Graceful)
    }

    private fun force(processes: List<ProcessHandle>): Map<Long, StopResult> {
        processes.forEach(ProcessHandle::destroyForcibly)
        awaitExits(processes, FORCED_EXIT_GRACE_MS)
        return resultsOf(processes, StopResult.Forced)
    }

    private fun awaitExits(
        processes: List<ProcessHandle>,
        timeoutMs: Long,
    ) {
        val startMs = clock()
        processes.forEach { process -> awaitExit(process, timeoutMs - (clock() - startMs)) }
    }

    private fun awaitExit(
        process: ProcessHandle,
        remainingMs: Long,
    ) {
        if (remainingMs <= 0) return
        try {
            process.onExit().get(remainingMs, TimeUnit.MILLISECONDS)
        } catch (ignoredStillRunning: TimeoutException) {
            return
        }
    }
}

private fun resultsOf(
    processes: List<ProcessHandle>,
    resultIfExited: StopResult,
): Map<Long, StopResult> = processes.associate { process -> process.pid() to resultOf(process, resultIfExited) }

private fun resultOf(
    process: ProcessHandle,
    resultIfExited: StopResult,
): StopResult = if (process.isAlive) StopResult.StillRunning else resultIfExited
