package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.failureText
import com.mitsinsar.cdb.cli.screenshot.ShotRequest
import com.mitsinsar.cdb.cli.screenshot.compare.CompareOutcome
import com.mitsinsar.cdb.cli.screenshot.compare.CompareSettings
import com.mitsinsar.cdb.cli.screenshot.compare.ComparedSave
import com.mitsinsar.cdb.cli.screenshot.compare.ComparedScreenshot
import com.mitsinsar.cdb.cli.screenshot.compare.comparedScreenshotJson
import com.mitsinsar.cdb.cli.screenshot.compare.comparedText
import com.mitsinsar.cdb.cli.screenshot.compare.takeComparedShot
import com.mitsinsar.cdb.cli.screenshot.screenCaptureNotes
import com.mitsinsar.cdb.mcp.tools.cdb.ScreenshotRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import java.nio.file.Path

internal fun comparedAnswer(
    request: ScreenshotRequest,
    settings: CompareSettings,
    runner: CommandRunner,
): ToolAnswer {
    val output = request.output ?: return ToolAnswer.InvalidArguments(McpCompareText.NEEDS_OUTPUT)
    val shot = ShotRequest(request.app, windowOf(request.window), Path.of(output))
    return when (val compared = takeComparedShot(shot, settings, runner)) {
        is ComparedSave.Failed -> ToolAnswer.Failed(withWarnings(failureText(compared.failure), compared.notes))
        is ComparedSave.Finished -> finishedAnswer(compared.compared)
    }
}

private fun finishedAnswer(compared: ComparedScreenshot): ToolAnswer {
    val text = withWarnings(comparedText(compared), screenCaptureNotes(compared.result))
    val images = listOf(compared.result.pngBase64) + listOfNotNull(differenceImageOf(compared.outcome))
    return ToolAnswer.Succeeded(text, comparedScreenshotJson(compared), images)
}

private fun differenceImageOf(outcome: CompareOutcome.Finished): String? =
    (outcome as? CompareOutcome.Differed)?.let { differed -> base64Of(differed.diffPng) }
