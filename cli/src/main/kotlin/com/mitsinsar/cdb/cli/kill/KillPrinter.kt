package com.mitsinsar.cdb.cli.kill

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.KillText
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.stop.StopMode
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.stop.StopResult
import com.mitsinsar.cdb.cli.stop.StoppedApp
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue

private const val HOW_GRACEFUL = "graceful"
private const val HOW_FORCED = "forced"
private const val HOW_STILL_RUNNING = "still_running"

internal object KillPrinter {
    fun text(
        stopped: List<StoppedApp>,
        plan: StopPlan,
    ): String = stopped.joinToString("\n") { app -> lineOf(app, plan) }

    fun json(stopped: List<StoppedApp>): JsonArray = JsonArray(stopped.map(::jsonOf))

    fun problems(
        checked: List<CheckedApp>,
        stopped: List<StoppedApp>,
        plan: StopPlan,
    ): List<String> {
        val stillRunning = stopped.filter { app -> app.result == StopResult.StillRunning }
        return checked.mapNotNull(::refusalOf) + stillRunning.map { app -> stillRunningAdvice(app.portFile, plan) }
    }
}

private fun refusalOf(checked: CheckedApp): String? =
    when (checked) {
        is CheckedApp.Verified -> null
        is CheckedApp.Stale -> KillText.staleApp(labelOf(checked.portFile), checked.portFile.pid)
        is CheckedApp.Gone -> KillText.noProcess(labelOf(checked.portFile), checked.portFile.pid)
        is CheckedApp.Unverifiable -> KillText.unverifiable(labelOf(checked.portFile), checked.portFile.pid)
    }

private fun stillRunningAdvice(
    app: PortFile,
    plan: StopPlan,
): String {
    if (plan.mode == StopMode.GRACEFUL_ONLY) return KillText.notForced(labelOf(app), app.pid)
    return KillText.survivedForce(labelOf(app))
}

private fun lineOf(
    app: StoppedApp,
    plan: StopPlan,
): String =
    when (app.result) {
        StopResult.Graceful -> KillText.stopped(labelOf(app.portFile))
        StopResult.Forced -> forcedLine(labelOf(app.portFile), plan)
        StopResult.StillRunning -> KillText.stillRunning(labelOf(app.portFile))
    }

private fun forcedLine(
    appLabel: String,
    plan: StopPlan,
): String {
    if (plan.mode == StopMode.FORCED_ONLY) return KillText.forced(appLabel)
    return KillText.forcedAfter(appLabel, DurationText.of(plan.graceMs))
}

private fun jsonOf(app: StoppedApp): JsonValue =
    jsonObjectOf(
        "name" to JsonString(app.portFile.name),
        "pid" to jsonNumber(app.portFile.pid),
        "how" to JsonString(howOf(app.result)),
    )

private fun howOf(result: StopResult): String =
    when (result) {
        StopResult.Graceful -> HOW_GRACEFUL
        StopResult.Forced -> HOW_FORCED
        StopResult.StillRunning -> HOW_STILL_RUNNING
    }

private fun labelOf(app: PortFile): String = CliText.appLabel(app.name, app.pid)
