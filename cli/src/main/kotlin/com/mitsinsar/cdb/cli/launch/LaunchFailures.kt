package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.stop.StopResult

internal class LaunchFailures(
    private val stopper: LaunchStopper,
) {
    fun failedEarly(
        running: RunningLaunch,
        settings: LaunchSettings,
        failed: ReadinessState.FailedEarly,
    ): LaunchResult.Failed {
        val cleanup = cleanUp(running, settings)
        return LaunchResult.Failed(noApp(LaunchPrinter.failedEarly(failed, failureContext(running, settings), cleanup)))
    }

    fun timedOut(
        running: RunningLaunch,
        settings: LaunchSettings,
        timedOut: ReadinessState.TimedOut,
    ): LaunchResult.Failed {
        val cleanup = cleanUp(running, settings)
        val message = LaunchPrinter.timedOut(timedOut, failureContext(running, settings), cleanup)
        return LaunchResult.Failed(CommandFailure(ExitCode.CHECK_FAILED, message))
    }

    fun failedToLoad(
        running: RunningLaunch,
        settings: LaunchSettings,
        failure: CommandFailure,
    ): LaunchResult.Failed {
        val cleanup = cleanUp(running, settings)
        val message = LaunchPrinter.failedToLoad(failure.message, failureContext(running, settings), cleanup)
        return LaunchResult.Failed(failure.copy(message = message))
    }

    fun appsUnreadable(
        running: RunningLaunch,
        settings: LaunchSettings,
        problem: String,
    ): LaunchResult.Failed {
        val cleanup = cleanUp(running, settings)
        return LaunchResult.Failed(noApp(LaunchPrinter.withCleanup(problem, cleanup)))
    }

    private fun cleanUp(
        running: RunningLaunch,
        settings: LaunchSettings,
    ): Cleanup {
        val cleanup = stopLeftovers(running, settings)
        discardSetupAfter(running, cleanup)
        return cleanup
    }

    private fun stopLeftovers(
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
}

private fun failureContext(
    running: RunningLaunch,
    settings: LaunchSettings,
): FailureContext {
    val logTail = running.logFile?.let(::readLogTail).orEmpty()
    return FailureContext(settings.timeoutMs, targetLabel(running.target), running.logFile, logTail)
}
