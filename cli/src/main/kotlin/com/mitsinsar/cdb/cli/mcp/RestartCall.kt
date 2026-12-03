package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.kill.DEFAULT_KILL_TIMEOUT_MS
import com.mitsinsar.cdb.cli.launch.DEFAULT_LAUNCH_TIMEOUT_MS
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.restart.RestartOutcome
import com.mitsinsar.cdb.cli.restart.RestartPrinter
import com.mitsinsar.cdb.cli.restart.RestartSettings
import com.mitsinsar.cdb.cli.restart.RestartTarget
import com.mitsinsar.cdb.cli.restart.RestartTools
import com.mitsinsar.cdb.cli.restart.Restarter
import com.mitsinsar.cdb.cli.restart.restartTargetFor
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.mcp.tools.cdb.RestartRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal class RestartCall(
    private val directory: AppDirectory,
    private val records: LaunchRecordStore,
    private val toolsFor: ((String) -> Unit) -> RestartTools,
) {
    fun restart(request: RestartRequest): ToolAnswer =
        restartTarget(restartTargetFor(directory, records, request.app), request)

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
        environment = givenEnvironmentOf(request.locale, request.timeZone, request.scale),
    )
