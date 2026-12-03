package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.ScreenshotText
import java.nio.file.Path

internal sealed interface PngSave {
    data class Saved(
        val path: Path,
    ) : PngSave

    data class Failed(
        val failure: CommandFailure,
    ) : PngSave
}

internal fun savePng(
    png: ByteArray,
    output: Path,
): PngSave =
    when (val write = writePng(png, output)) {
        is PngWrite.Written -> PngSave.Saved(write.path)
        is PngWrite.Failed -> PngSave.Failed(unwritable(output, write.reason))
    }

private fun unwritable(
    output: Path,
    reason: String,
): CommandFailure = CommandFailure(ExitCode.BAD_USAGE, ScreenshotText.unwritable(absolutePathOf(output), reason))
