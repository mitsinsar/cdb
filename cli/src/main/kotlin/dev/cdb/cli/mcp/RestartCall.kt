package dev.cdb.cli.mcp

import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import dev.cdb.cli.kill.DEFAULT_KILL_TIMEOUT_MS
import dev.cdb.cli.launch.DEFAULT_LAUNCH_TIMEOUT_MS
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.launchrecord.LaunchSearch
import dev.cdb.cli.restart.RestartOutcome
import dev.cdb.cli.restart.RestartPrinter
import dev.cdb.cli.restart.RestartSettings
import dev.cdb.cli.restart.RestartTarget
import dev.cdb.cli.restart.RestartTools
import dev.cdb.cli.restart.Restarter
import dev.cdb.cli.restart.chooseRestartTarget
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.mcp.tools.cdb.RestartRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer

internal class RestartCall(
    private val directory: AppDirectory,
    private val records: LaunchRecordStore,
    private val toolsFor: ((String) -> Unit) -> RestartTools,
) {
    fun restart(request: RestartRequest): ToolAnswer {
        val running =
            when (val apps = readRunningApps(directory)) {
                is RunningApps.Listed -> apps.apps
                is RunningApps.Unreadable -> return failedWith(appsUnreadable(apps))
            }
        val target = chooseRestartTarget(LaunchSearch(running, records.list(), request.app), directory.home)
        return restartTarget(target, request)
    }

    private fun restartTarget(
        target: RestartTarget,
        request: RestartRequest,
    ): ToolAnswer {
        val warnings = mutableListOf<String>()
        val outcome = Restarter(toolsFor(warnings::add)).restart(target, settingsOf(request))
        return answerOf(outcome, warnings)
    }
}

private fun answerOf(
    outcome: RestartOutcome,
    warnings: List<String>,
): ToolAnswer =
    when (outcome) {
        is RestartOutcome.Restarted -> succeeded(RestartPrinter.text(outcome), RestartPrinter.json(outcome), warnings)
        is RestartOutcome.Failed -> failedWith(outcome.failure)
    }

private fun settingsOf(request: RestartRequest): RestartSettings =
    RestartSettings(
        env = request.env,
        stopTimeoutMs = request.stopTimeoutMs ?: DEFAULT_KILL_TIMEOUT_MS,
        timeoutMs = request.timeoutMs ?: DEFAULT_LAUNCH_TIMEOUT_MS,
        isKeptOnFailure = false,
    )
