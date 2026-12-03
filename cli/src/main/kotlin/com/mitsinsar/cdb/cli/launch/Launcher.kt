package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.stop.StopResult
import com.mitsinsar.cdb.client.discovery.AppDirectoryException
import com.mitsinsar.cdb.protocol.discovery.PortFile
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

internal data class LaunchSettings(
    val until: Until,
    val timeoutMs: Long,
    val isAttached: Boolean,
    val log: Path?,
    val isKeptOnFailure: Boolean,
)

internal data class LaunchTools(
    val starter: AppProcessStarter,
    val watch: ReadinessWatch,
    val stopper: LaunchStopper,
    val runningLaunches: RunningLaunches,
    val clock: () -> Long,
    val onShutdown: (() -> Unit) -> AutoCloseable,
)

internal data class RunningLaunch(
    val target: LaunchTarget,
    val started: StartedLaunch,
    val logFile: Path?,
    val tee: OutputTee?,
    val initScript: Path?,
)

internal enum class Cleanup { NOTHING_LEFT, STOPPED, STILL_RUNNING, KEPT }

internal sealed interface LaunchResult {
    data class Ready(
        val app: LaunchedApp,
        val others: List<PortFile>,
        val running: RunningLaunch,
    ) : LaunchResult

    data class Failed(
        val failure: CommandFailure,
    ) : LaunchResult
}

private sealed interface StartAttempt {
    data class Running(
        val running: RunningLaunch,
    ) : StartAttempt

    data class NotStarted(
        val failure: CommandFailure,
    ) : StartAttempt
}

internal class Launcher(
    private val tools: LaunchTools,
    private val reportStage: (StageReport) -> Unit,
) {
    fun launch(
        spec: LaunchSpec,
        settings: LaunchSettings,
    ): LaunchResult {
        val running =
            when (val attempt = start(spec, outputOf(settings, spec.options))) {
                is StartAttempt.NotStarted -> return LaunchResult.Failed(attempt.failure)
                is StartAttempt.Running -> attempt.running
            }
        val result = settle(running, settings)
        when (result) {
            is LaunchResult.Ready -> deleteInitScriptOf(running)
            is LaunchResult.Failed -> running.tee?.close()
        }
        return result
    }

    fun awaitExit(running: RunningLaunch): Int =
        try {
            running.started.process.waitFor()
        } finally {
            running.tee?.close()
        }

    private fun start(
        spec: LaunchSpec,
        output: AppOutput,
    ): StartAttempt {
        val setupProblem = writeInitScriptFor(spec) ?: copyBundleFor(spec, tools.runningLaunches)
        if (setupProblem != null) return StartAttempt.NotStarted(noApp(setupProblem))
        val attempt = startWithLog(spec, output)
        if (attempt is StartAttempt.NotStarted) discardSetupOf(spec)
        return attempt
    }

    private fun startWithLog(
        spec: LaunchSpec,
        output: AppOutput,
    ): StartAttempt {
        val newLogFile = output.logFile?.takeIf(Files::notExists)
        val logProblem = output.logFile?.let(::createLog)
        if (logProblem != null) return StartAttempt.NotStarted(noApp(logProblem))
        return try {
            val started = tools.starter.start(ProcessStart(buildProcess(spec), spec.options.cwd), output)
            val launch = StartedLaunch(started.process, spec.options.launchId)
            StartAttempt.Running(RunningLaunch(spec.target, launch, output.logFile, started.tee, initScriptOf(spec)))
        } catch (error: IOException) {
            newLogFile?.let(::deleteUnusedLog)
            StartAttempt.NotStarted(noApp(LaunchText.couldNotStart(targetLabel(spec.target), reasonOf(error))))
        }
    }

    private fun createLog(logFile: Path): String? =
        try {
            createLogFile(logFile)
            null
        } catch (error: IOException) {
            LaunchText.couldNotWriteLog(logFile.toString(), reasonOf(error))
        }

    private fun settle(
        running: RunningLaunch,
        settings: LaunchSettings,
    ): LaunchResult {
        val readiness = LaunchReadiness(settings.until, settings.timeoutMs, tools.clock)
        val state =
            try {
                awaitStoppingOnShutdown(running, settings, readiness)
            } catch (error: AppDirectoryException) {
                val cleanup = cleanUp(running, settings)
                return LaunchResult.Failed(noApp(LaunchPrinter.withCleanup(error.message, cleanup)))
            }
        return when (state) {
            is ReadinessState.Ready -> {
                LaunchResult.Ready(
                    LaunchedApp(state.portFile, running.started.launchId, running.logFile),
                    state.others,
                    running,
                )
            }

            is ReadinessState.FailedEarly -> {
                failedEarly(running, settings, state)
            }

            is ReadinessState.TimedOut -> {
                timedOut(running, settings, state)
            }
        }
    }

    private fun awaitStoppingOnShutdown(
        running: RunningLaunch,
        settings: LaunchSettings,
        readiness: LaunchReadiness,
    ): ReadinessState.Settled {
        val onNewStage = { stage: LaunchStage -> reportStage(StageReport(stage, running.target, running.logFile)) }
        if (settings.isKeptOnFailure) return tools.watch.await(running.started, readiness, onNewStage)
        val stopOnShutdown =
            tools.onShutdown {
                tools.stopper.stop(tools.stopper.leftoversOf(running.started))
                deleteInitScriptOf(running)
            }
        return stopOnShutdown.use { tools.watch.await(running.started, readiness, onNewStage) }
    }

    private fun failedEarly(
        running: RunningLaunch,
        settings: LaunchSettings,
        failed: ReadinessState.FailedEarly,
    ): LaunchResult {
        val cleanup = cleanUp(running, settings)
        return LaunchResult.Failed(noApp(LaunchPrinter.failedEarly(failed, failureContext(running, settings), cleanup)))
    }

    private fun timedOut(
        running: RunningLaunch,
        settings: LaunchSettings,
        timedOut: ReadinessState.TimedOut,
    ): LaunchResult {
        val cleanup = cleanUp(running, settings)
        val message = LaunchPrinter.timedOut(timedOut, failureContext(running, settings), cleanup)
        return LaunchResult.Failed(CommandFailure(ExitCode.CHECK_FAILED, message))
    }

    private fun cleanUp(
        running: RunningLaunch,
        settings: LaunchSettings,
    ): Cleanup {
        val cleanup = stopLeftovers(tools.stopper, running, settings)
        if (cleanup != Cleanup.KEPT) discardSetupOf(running)
        return cleanup
    }
}

private fun stopLeftovers(
    stopper: LaunchStopper,
    running: RunningLaunch,
    settings: LaunchSettings,
): Cleanup {
    val leftovers = stopper.leftoversOf(running.started)
    if (leftovers.processes.isEmpty()) return Cleanup.NOTHING_LEFT
    if (settings.isKeptOnFailure) return Cleanup.KEPT
    val results = stopper.stop(leftovers)
    if (StopResult.StillRunning in results) return Cleanup.STILL_RUNNING
    return Cleanup.STOPPED
}

private fun failureContext(
    running: RunningLaunch,
    settings: LaunchSettings,
): FailureContext {
    val logTail = running.logFile?.let(::readLogTail).orEmpty()
    return FailureContext(settings.timeoutMs, targetLabel(running.target), running.logFile, logTail)
}

private fun deleteInitScriptOf(running: RunningLaunch) {
    running.initScript?.let(::deleteInitScript)
}

private fun discardSetupOf(running: RunningLaunch) {
    deleteInitScriptOf(running)
    deleteCopyOf(running.target)
}

private fun discardSetupOf(spec: LaunchSpec) {
    initScriptOf(spec)?.let(::deleteInitScript)
    deleteCopyOf(spec.target)
}

private fun noApp(problem: String): CommandFailure = CommandFailure(ExitCode.NO_APP, problem)

internal fun reasonOf(error: IOException): String = error.message ?: error.javaClass.simpleName
