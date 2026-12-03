package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult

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
