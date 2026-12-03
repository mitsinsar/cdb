package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.screenshot.PngSave
import com.mitsinsar.cdb.cli.screenshot.ShotRequest
import com.mitsinsar.cdb.cli.screenshot.decodePng
import com.mitsinsar.cdb.cli.screenshot.invalidImage
import com.mitsinsar.cdb.cli.screenshot.notPng
import com.mitsinsar.cdb.cli.screenshot.pixelImageOf
import com.mitsinsar.cdb.cli.screenshot.readPng
import com.mitsinsar.cdb.cli.screenshot.savePng
import com.mitsinsar.cdb.cli.screenshot.screenCaptureNotes
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.nio.file.Path

internal sealed interface ComparedSave {
    data class Finished(
        val compared: ComparedScreenshot,
    ) : ComparedSave

    data class Failed(
        val failure: CommandFailure,
        val notes: List<String> = emptyList(),
    ) : ComparedSave
}

internal fun takeComparedShot(
    request: ShotRequest,
    settings: CompareSettings,
    runner: CommandRunner,
): ComparedSave {
    val prepared =
        when (val check = checkedBaseline(settings, request.output)) {
            is BaselineCheck.Ready -> check.prepared
            is BaselineCheck.Refused -> return ComparedSave.Failed(check.failure)
        }
    val command = Command.Screenshot(request.window, withTree = settings.maskTags.isNotEmpty())
    return when (val captured = typedOutcomeOf<CommandResult.ScreenshotResult>(runner.run(request.app, command))) {
        is TypedOutcome.Failed -> ComparedSave.Failed(captured.failure)
        is TypedOutcome.Answered -> compareSaved(captured.answer, request.output, prepared)
    }
}

private fun compareSaved(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    output: Path,
    prepared: PreparedCompare,
): ComparedSave {
    val captured =
        when (val saved = saveForCompare(answer, output)) {
            is CapturedSave.Failed -> return ComparedSave.Failed(saved.failure)
            is CapturedSave.Saved -> saved.captured
        }
    return when (val outcome = compareScreenshot(answer, captured, prepared)) {
        is CompareOutcome.Failed -> {
            ComparedSave.Failed(outcome.failure, screenCaptureNotes(answer.result))
        }

        is CompareOutcome.Finished -> {
            ComparedSave.Finished(ComparedScreenshot(captured.path, answer.result, prepared.settings, outcome))
        }
    }
}

private sealed interface CapturedSave {
    data class Saved(
        val captured: CapturedImage,
    ) : CapturedSave

    data class Failed(
        val failure: CommandFailure,
    ) : CapturedSave
}

private fun saveForCompare(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    output: Path,
): CapturedSave {
    val png = decodePng(answer.result.pngBase64) ?: return CapturedSave.Failed(invalidImage(answer.app))
    val image = readPng(png) ?: return CapturedSave.Failed(notPng(answer.app))
    return when (val saved = savePng(png, output)) {
        is PngSave.Saved -> CapturedSave.Saved(CapturedImage(pixelImageOf(image), saved.path))
        is PngSave.Failed -> CapturedSave.Failed(saved.failure)
    }
}
