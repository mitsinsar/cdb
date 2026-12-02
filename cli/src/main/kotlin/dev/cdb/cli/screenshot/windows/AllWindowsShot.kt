package dev.cdb.cli.screenshot.windows

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.screenshot.PngSave
import dev.cdb.cli.screenshot.savePng
import dev.cdb.cli.text.LINE_BREAK
import dev.cdb.protocol.window.WindowInfo
import java.nio.file.Path

internal class SavedWindowShot(
    val shot: WindowShot,
    val path: Path,
) {
    val window: WindowInfo get() = shot.window
}

internal sealed interface AllWindowsOutcome {
    class Saved(
        val shots: List<SavedWindowShot>,
        val notes: List<String>,
    ) : AllWindowsOutcome

    data class Failed(
        val failure: CommandFailure,
    ) : AllWindowsOutcome
}

internal fun takeAllWindowShots(
    appQuery: String?,
    output: Path,
    runner: CommandRunner,
): AllWindowsOutcome =
    when (val capture = captureAllWindows(appQuery, runner)) {
        is AllWindowsCapture.Failed -> AllWindowsOutcome.Failed(capture.failure)
        is AllWindowsCapture.Captured -> saveAll(capture, output)
    }

private fun saveAll(
    capture: AllWindowsCapture.Captured,
    output: Path,
): AllWindowsOutcome {
    val saved = mutableListOf<SavedWindowShot>()
    for (shot in capture.shots) {
        when (val written = savePng(shot.png, windowFileOf(output, shot.window.index))) {
            is PngSave.Failed -> return AllWindowsOutcome.Failed(withWritten(written.failure, saved))
            is PngSave.Saved -> saved.add(SavedWindowShot(shot, written.path))
        }
    }
    return AllWindowsOutcome.Saved(saved, capture.notes)
}

private fun withWritten(
    failure: CommandFailure,
    saved: List<SavedWindowShot>,
): CommandFailure {
    if (saved.isEmpty()) return failure
    val written = AllWindowsText.alreadyWritten(saved.map { shot -> shot.path })
    return failure.copy(message = "${failure.message}$LINE_BREAK$written")
}
