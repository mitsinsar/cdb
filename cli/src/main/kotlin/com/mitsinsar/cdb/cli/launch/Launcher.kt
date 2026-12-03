package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.launch.bundle.AgentRequest
import com.mitsinsar.cdb.cli.launch.bundle.OwnRuntimeAgentLoader
import com.mitsinsar.cdb.cli.launch.bundle.OwnRuntimeLoad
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
    val ownRuntime: OwnRuntimeAgentLoader,
    val clock: () -> Long,
    val wallClock: () -> Long,
    val onShutdown: (() -> Unit) -> AutoCloseable,
)

internal data class RunningLaunch(
    val target: LaunchTarget,
    val started: StartedLaunch,
    val logFile: Path?,
    val tee: OutputTee?,
    val initScript: Path?,
)

private val NO_AGENT_IN_TIME = ReadinessState.TimedOut(LaunchStage.PROCESS_STARTED, hasExitedCleanly = false)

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
    private val failures = LaunchFailures(tools.stopper)

    fun launch(
        spec: LaunchSpec,
        settings: LaunchSettings,
    ): LaunchResult {
        val running =
            when (val attempt = start(spec, outputOf(settings, spec.options))) {
                is StartAttempt.NotStarted -> return LaunchResult.Failed(attempt.failure)
                is StartAttempt.Running -> attempt.running
            }
        val readiness = LaunchReadiness(settings.until, settings.timeoutMs, tools.clock)
        val result =
            ownRuntimeAgentOf(spec)?.let { request -> loadOwnRuntimeAgent(request, running, settings) }
                ?: settle(running, settings, readiness)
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
        val setupProblem = writeInitScriptFor(spec) ?: copyBundleFor(spec, tools.runningLaunches, tools.wallClock())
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

    private fun loadOwnRuntimeAgent(
        request: AgentRequest,
        running: RunningLaunch,
        settings: LaunchSettings,
    ): LaunchResult.Failed? {
        val deadlineMs = deadlineAfter(tools.clock(), settings.timeoutMs)
        val process = running.started.process
        val load = stoppingOnShutdown(running, settings) { tools.ownRuntime.load(process, request, deadlineMs) }
        return when (load) {
            is OwnRuntimeLoad.Loaded -> null
            is OwnRuntimeLoad.LauncherExited -> failures.failedEarly(running, settings, exitedEarly(load))
            OwnRuntimeLoad.NoJvmInTime -> failures.timedOut(running, settings, NO_AGENT_IN_TIME)
            is OwnRuntimeLoad.Failed -> failures.failedToLoad(running, settings, load.failure)
        }
    }

    private fun settle(
        running: RunningLaunch,
        settings: LaunchSettings,
        readiness: LaunchReadiness,
    ): LaunchResult {
        val onNewStage = { stage: LaunchStage -> reportStage(StageReport(stage, running.target, running.logFile)) }
        val state =
            try {
                stoppingOnShutdown(running, settings) { tools.watch.await(running.started, readiness, onNewStage) }
            } catch (error: AppDirectoryException) {
                return failures.appsUnreadable(running, settings, error.message)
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
                failures.failedEarly(running, settings, state)
            }

            is ReadinessState.TimedOut -> {
                failures.timedOut(running, settings, state)
            }
        }
    }

    private fun <T> stoppingOnShutdown(
        running: RunningLaunch,
        settings: LaunchSettings,
        action: () -> T,
    ): T {
        if (settings.isKeptOnFailure) return action()
        val stopOnShutdown =
            tools.onShutdown {
                tools.stopper.stop(tools.stopper.leftoversOf(running.started))
                deleteInitScriptOf(running)
            }
        return stopOnShutdown.use { action() }
    }
}

private fun deleteInitScriptOf(running: RunningLaunch) {
    running.initScript?.let(::deleteInitScript)
}

private fun discardSetupOf(spec: LaunchSpec) {
    initScriptOf(spec)?.let(::deleteInitScript)
    deleteCopyOf(spec.target)
}

private fun exitedEarly(exited: OwnRuntimeLoad.LauncherExited): ReadinessState.FailedEarly =
    ReadinessState.FailedEarly(exited.exitCode)

internal fun noApp(problem: String): CommandFailure = CommandFailure(ExitCode.NO_APP, problem)

internal fun reasonOf(error: IOException): String = error.message ?: error.javaClass.simpleName
