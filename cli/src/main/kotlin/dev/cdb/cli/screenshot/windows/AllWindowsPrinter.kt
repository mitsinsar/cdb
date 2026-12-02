package dev.cdb.cli.screenshot.windows

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.screenshot.ShotReport
import dev.cdb.cli.screenshot.screenCaptureNotes
import dev.cdb.cli.screenshot.screenshotJson
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import java.nio.file.Path

private const val LINE_BREAK = "\n"

internal fun allWindowsReport(outcome: AllWindowsOutcome): ShotReport =
    when (outcome) {
        is AllWindowsOutcome.Failed -> ShotReport.Failed(outcome.failure)
        is AllWindowsOutcome.Saved -> savedReport(outcome)
    }

internal fun windowShotJson(
    shot: WindowShot,
    path: Path?,
): JsonObject {
    val windowFields =
        mapOf(
            "window" to jsonNumber(shot.window.index.toLong()),
            "title" to JsonString(shot.window.title),
        )
    val pathField = path?.let { saved -> mapOf("path" to JsonString(saved.toString())) }.orEmpty()
    return JsonObject(windowFields + pathField + screenshotJson(shot.result).fields)
}

internal fun allWindowsJson(shots: List<JsonObject>): JsonObject = JsonObject(mapOf("windows" to JsonArray(shots)))

private fun savedReport(saved: AllWindowsOutcome.Saved): ShotReport {
    val text = saved.shots.joinToString(LINE_BREAK) { shot -> shot.path.toString() }
    val json = allWindowsJson(saved.shots.map { shot -> windowShotJson(shot.shot, shot.path) })
    val captureNotes = saved.shots.flatMap { shot -> screenCaptureNotes(shot.shot.result) }.distinct()
    return ShotReport.Printed(text, json, saved.notes + captureNotes)
}
