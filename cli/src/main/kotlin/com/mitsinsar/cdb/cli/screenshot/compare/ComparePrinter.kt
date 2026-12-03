package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonNumberOrNull
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.screenshot.ShotReport
import com.mitsinsar.cdb.cli.screenshot.absolutePathOf
import com.mitsinsar.cdb.cli.screenshot.savedScreenshotJson
import com.mitsinsar.cdb.cli.screenshot.screenCaptureNotes
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.nio.file.Path

internal fun comparedText(compared: ComparedScreenshot): String {
    val paths = ComparedPaths(compared.path, absolutePathOf(compared.settings.baseline))
    return when (val outcome = compared.outcome) {
        is CompareOutcome.Matched -> CompareText.matched(paths, outcome.comparison)
        is CompareOutcome.Differed -> CompareText.differed(paths, outcome, compared.settings.tolerance)
        is CompareOutcome.SizeMismatch -> CompareText.sizeMismatch(paths, compared.result, outcome.mismatch)
    }
}

internal fun comparedReport(shot: ComparedSave): ShotReport =
    when (shot) {
        is ComparedSave.Failed -> ShotReport.Failed(shot.failure, shot.notes)
        is ComparedSave.Finished -> finishedReport(shot.compared)
    }

private fun finishedReport(compared: ComparedScreenshot): ShotReport {
    val exitCode = if (compared.outcome is CompareOutcome.Matched) ExitCode.DONE else ExitCode.CHECK_FAILED
    val notes = screenCaptureNotes(compared.result)
    return ShotReport.Printed(comparedText(compared), comparedScreenshotJson(compared), notes, exitCode)
}

internal data class ComparedScreenshot(
    val path: Path,
    val result: CommandResult.ScreenshotResult,
    val settings: CompareSettings,
    val outcome: CompareOutcome.Finished,
)

internal fun comparedScreenshotJson(compared: ComparedScreenshot): JsonObject =
    JsonObject(savedScreenshotJson(compared.path, compared.result).fields + ("compare" to compareJson(compared)))

private fun compareJson(compared: ComparedScreenshot): JsonObject {
    val outcome = compared.outcome
    val baselineFields =
        mapOf(
            "baseline" to JsonString(absolutePathOf(compared.settings.baseline).toString()),
            "matches" to JsonBoolean(outcome is CompareOutcome.Matched),
        ) + baselineSizeJson(compared)
    val settingFields =
        jsonObjectOf(
            "threshold" to jsonNumber(compared.settings.threshold.toLong()),
            "tolerance" to JsonNumber(compared.settings.tolerance),
            "diffPath" to diffPathJson(outcome),
        ).fields
    return JsonObject(baselineFields + countsJson(comparisonOf(outcome)) + settingFields)
}

private fun baselineSizeJson(compared: ComparedScreenshot): Map<String, JsonValue> {
    val outcome = compared.outcome
    val width = if (outcome is CompareOutcome.SizeMismatch) outcome.mismatch.baselineWidth else compared.result.width
    val height = if (outcome is CompareOutcome.SizeMismatch) outcome.mismatch.baselineHeight else compared.result.height
    return mapOf("baselineWidth" to jsonNumber(width.toLong()), "baselineHeight" to jsonNumber(height.toLong()))
}

private fun countsJson(comparison: PixelComparison.Compared?): Map<String, JsonValue> =
    mapOf(
        "comparedPixels" to jsonNumberOrNull(comparison?.comparedPixels?.toLong()),
        "maskedPixels" to jsonNumberOrNull(comparison?.maskedPixels?.toLong()),
        "differentPixels" to jsonNumberOrNull(comparison?.differentPixels?.toLong()),
        "differentRatio" to (comparison?.let { compared -> JsonNumber(compared.differentRatio) } ?: JsonNull),
    )

private fun comparisonOf(outcome: CompareOutcome.Finished): PixelComparison.Compared? =
    when (outcome) {
        is CompareOutcome.Matched -> outcome.comparison
        is CompareOutcome.Differed -> outcome.comparison
        is CompareOutcome.SizeMismatch -> null
    }

private fun diffPathJson(outcome: CompareOutcome.Finished): JsonValue {
    if (outcome !is CompareOutcome.Differed) return JsonNull
    return JsonString(outcome.diffPath.toString())
}
