package dev.cdb.cli.launch

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.discovery.AppDirectoryException
import dev.cdb.protocol.discovery.PortFile
import java.io.IOException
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
    val clock: () -> Long,
)

internal data class RunningLaunch(
    val target: LaunchTarget,
    val started: StartedLaunch,
    val logFile: Path?,
    val tee: OutputTee?,
)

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
    private val reportStage: (LaunchStage) -> Unit,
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
        if (result is LaunchResult.Failed) running.tee?.close()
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
        val logProblem = output.logFile?.let(::createLog)
        if (logProblem != null) return StartAttempt.NotStarted(noApp(logProblem))
        return try {
            val started = tools.starter.start(ProcessStart(buildProcess(spec), spec.options.cwd), output)
            val launch = StartedLaunch(started.process, spec.options.launchId)
            StartAttempt.Running(RunningLaunch(spec.target, launch, output.logFile, started.tee))
        } catch (error: IOException) {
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
                tools.watch.await(running.started, readiness, reportStage)
            } catch (error: AppDirectoryException) {
                tools.stopper.stop(running.started)
                return LaunchResult.Failed(noApp(error.message))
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

    private fun failedEarly(
        running: RunningLaunch,
        settings: LaunchSettings,
        failed: ReadinessState.FailedEarly,
    ): LaunchResult {
        stopUnlessKept(running, settings)
        return LaunchResult.Failed(noApp(LaunchPrinter.failedEarly(failed, failureContext(running, settings))))
    }

    private fun timedOut(
        running: RunningLaunch,
        settings: LaunchSettings,
        timedOut: ReadinessState.TimedOut,
    ): LaunchResult {
        stopUnlessKept(running, settings)
        val message = LaunchPrinter.timedOut(timedOut, failureContext(running, settings), aftermathOf(settings))
        return LaunchResult.Failed(CommandFailure(ExitCode.CHECK_FAILED, message))
    }

    private fun stopUnlessKept(
        running: RunningLaunch,
        settings: LaunchSettings,
    ) {
        if (!settings.isKeptOnFailure) tools.stopper.stop(running.started)
    }
}

private fun failureContext(
    running: RunningLaunch,
    settings: LaunchSettings,
): FailureContext {
    val logTail = running.logFile?.let(::readLogTail).orEmpty()
    return FailureContext(settings.timeoutMs, targetLabel(running.target), running.logFile, logTail)
}

private fun aftermathOf(settings: LaunchSettings): String {
    if (settings.isKeptOnFailure) return LaunchOutcomeText.KEPT_RUNNING
    return LaunchOutcomeText.STOPPED
}

private fun noApp(problem: String): CommandFailure = CommandFailure(ExitCode.NO_APP, problem)

private fun reasonOf(error: IOException): String = error.message ?: error.javaClass.simpleName
