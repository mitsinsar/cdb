package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.nio.file.Path

internal sealed interface PlainSave {
    data class Saved(
        val path: Path,
        val result: CommandResult.ScreenshotResult,
    ) : PlainSave

    data class Failed(
        val failure: CommandFailure,
    ) : PlainSave
}

internal fun takePlainShot(
    request: ShotRequest,
    runner: CommandRunner,
): PlainSave {
    val command = Command.Screenshot(request.window)
    return when (val captured = typedOutcomeOf<CommandResult.ScreenshotResult>(runner.run(request.app, command))) {
        is TypedOutcome.Failed -> PlainSave.Failed(captured.failure)
        is TypedOutcome.Answered -> savePlain(captured.answer, request.output)
    }
}

private fun savePlain(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    output: Path,
): PlainSave {
    val png = decodePng(answer.result.pngBase64) ?: return PlainSave.Failed(invalidImage(answer.app))
    return when (val saved = savePng(png, output)) {
        is PngSave.Saved -> PlainSave.Saved(saved.path, answer.result)
        is PngSave.Failed -> PlainSave.Failed(saved.failure)
    }
}
