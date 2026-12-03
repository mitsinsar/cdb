package com.mitsinsar.cdb.cli.screenshot.windows

import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.screenshot.ShotReport
import com.mitsinsar.cdb.cli.screenshot.screenCaptureNotes
import com.mitsinsar.cdb.cli.screenshot.screenshotJson
import com.mitsinsar.cdb.cli.text.LINE_BREAK
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import java.nio.file.Path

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
