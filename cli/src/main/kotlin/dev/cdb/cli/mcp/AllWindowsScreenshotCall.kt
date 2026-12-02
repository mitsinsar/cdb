package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.screenshot.screenCaptureNotes
import dev.cdb.cli.screenshot.windows.AllWindowsCapture
import dev.cdb.cli.screenshot.windows.AllWindowsText
import dev.cdb.cli.screenshot.windows.allWindowsJson
import dev.cdb.cli.screenshot.windows.captureAllWindows
import dev.cdb.cli.screenshot.windows.windowShotJson
import dev.cdb.mcp.tools.cdb.ToolAnswer

internal fun allWindowsAnswer(
    appQuery: String?,
    runner: CommandRunner,
): ToolAnswer =
    when (val capture = captureAllWindows(appQuery, runner)) {
        is AllWindowsCapture.Failed -> failedWith(capture.failure)
        is AllWindowsCapture.Captured -> capturedAnswer(capture)
    }

private fun capturedAnswer(capture: AllWindowsCapture.Captured): ToolAnswer {
    val shots = capture.shots
    val captureNotes = shots.flatMap { shot -> screenCaptureNotes(shot.result) }.distinct()
    val text =
        withWarnings(
            shots.joinToString(LINE_BREAK, transform = AllWindowsText::captured),
            capture.notes + captureNotes,
        )
    val json = allWindowsJson(shots.map { shot -> windowShotJson(shot, path = null) })
    return ToolAnswer.Succeeded(text, json, images = shots.map { shot -> base64Of(shot.png) })
}
