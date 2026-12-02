package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.screenshot.screenCaptureNotes
import dev.cdb.cli.screenshot.windows.AllWindowsCapture
import dev.cdb.cli.screenshot.windows.AllWindowsOutcome
import dev.cdb.cli.screenshot.windows.AllWindowsText
import dev.cdb.cli.screenshot.windows.WindowShot
import dev.cdb.cli.screenshot.windows.allWindowsJson
import dev.cdb.cli.screenshot.windows.captureAllWindows
import dev.cdb.cli.screenshot.windows.takeAllWindowShots
import dev.cdb.cli.screenshot.windows.windowShotJson
import dev.cdb.cli.text.LINE_BREAK
import dev.cdb.mcp.tools.cdb.ToolAnswer
import java.nio.file.Path

private class AnsweredWindow(
    val shot: WindowShot,
    val path: Path?,
)

internal fun allWindowsAnswer(
    appQuery: String?,
    output: Path?,
    runner: CommandRunner,
): ToolAnswer {
    if (output == null) return capturedAnswer(captureAllWindows(appQuery, runner))
    return when (val saved = takeAllWindowShots(appQuery, output, runner)) {
        is AllWindowsOutcome.Failed -> {
            failedWith(saved.failure)
        }

        is AllWindowsOutcome.Saved -> {
            windowsAnswer(
                saved.shots.map { shot ->
                    AnsweredWindow(shot.shot, shot.path)
                },
                saved.notes,
            )
        }
    }
}

private fun capturedAnswer(capture: AllWindowsCapture): ToolAnswer =
    when (capture) {
        is AllWindowsCapture.Failed -> {
            failedWith(capture.failure)
        }

        is AllWindowsCapture.Captured -> {
            windowsAnswer(
                capture.shots.map { shot ->
                    AnsweredWindow(shot, null)
                },
                capture.notes,
            )
        }
    }

private fun windowsAnswer(
    windows: List<AnsweredWindow>,
    notes: List<String>,
): ToolAnswer {
    val captureNotes = windows.flatMap { window -> screenCaptureNotes(window.shot.result) }.distinct()
    val lines = windows.map { window -> withSavedNote(AllWindowsText.captured(window.shot), window.path) }
    val json = allWindowsJson(windows.map { window -> windowShotJson(window.shot, window.path) })
    val images = windows.map { window -> base64Of(window.shot.png) }
    return ToolAnswer.Succeeded(withWarnings(lines.joinToString(LINE_BREAK), notes + captureNotes), json, images)
}
