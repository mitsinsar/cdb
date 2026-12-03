package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.nio.file.Path

internal sealed interface MarkedSave {
    data class Saved(
        val output: MarkedScreenshotOutput,
        val notes: List<String>,
    ) : MarkedSave

    data class Failed(
        val failure: CommandFailure,
    ) : MarkedSave
}

internal fun takeMarkedShot(
    request: ShotRequest,
    runner: CommandRunner,
    marks: MarkStore,
): MarkedSave {
    val command = Command.Screenshot(request.window, withTree = true)
    return when (val captured = typedOutcomeOf<CommandResult.ScreenshotResult>(runner.run(request.app, command))) {
        is TypedOutcome.Failed -> MarkedSave.Failed(captured.failure)
        is TypedOutcome.Answered -> saveMarked(captured.answer, request.output, marks)
    }
}

private fun saveMarked(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    output: Path,
    marks: MarkStore,
): MarkedSave {
    val shot =
        when (val marked = markScreenshot(answer.app, answer.result)) {
            is MarkedShot.Failed -> return MarkedSave.Failed(marked.failure)
            is MarkedShot.Drawn -> marked
        }
    val savedPath =
        when (val saved = savePng(shot.png, output)) {
            is PngSave.Failed -> return MarkedSave.Failed(saved.failure)
            is PngSave.Saved -> saved.path
        }
    val saveNote = saveMarks(answer.app, shot.numbered, marks)
    val notes = shot.notes + listOfNotNull(saveNote)
    return MarkedSave.Saved(MarkedScreenshotOutput(savedPath, answer.result, shot.numbered), notes)
}
