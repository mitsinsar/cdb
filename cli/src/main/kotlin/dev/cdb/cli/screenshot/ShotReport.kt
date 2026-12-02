package dev.cdb.cli.screenshot

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.ScreenshotText
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult

internal sealed interface ShotReport {
    data class Printed(
        val text: String,
        val json: JsonValue,
        val notes: List<String>,
        val exitCode: ExitCode = ExitCode.DONE,
    ) : ShotReport

    data class Failed(
        val failure: CommandFailure,
        val notes: List<String> = emptyList(),
    ) : ShotReport
}

internal fun screenCaptureNotes(result: CommandResult.ScreenshotResult): List<String> =
    listOfNotNull(ScreenshotText.SCREEN_CAPTURED.takeIf { result.method == CaptureMethod.SCREEN_CAPTURE })
