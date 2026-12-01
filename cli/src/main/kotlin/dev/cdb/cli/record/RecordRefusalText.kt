package dev.cdb.cli.record

import dev.cdb.cli.DurationText
import java.nio.file.Path

internal object RecordRefusalText {
    const val ONE_OUTPUT = "Give exactly one of ${RecordFlagNames.OUTPUT} and ${RecordFlagNames.FRAMES}."
    const val NOT_A_GIF =
        "cdb record writes GIF files, so ${RecordFlagNames.OUTPUT} needs a name ending in .gif, such as demo.gif. " +
            "For other formats, record PNG frames with ${RecordFlagNames.FRAMES}."

    fun fpsOutOfRange(
        fps: Int,
        range: IntRange,
    ): String = "${RecordFlagNames.FPS} needs a frame rate from ${range.first} to ${range.last}, not $fps."

    fun timeoutOutOfRange(maxMs: Long): String =
        "${RecordFlagNames.TIMEOUT} needs a duration above 0 and at most ${DurationText.inLargestUnit(maxMs)}."

    fun outputIsFolder(path: Path): String =
        "$path is a folder. Give a GIF file with ${RecordFlagNames.OUTPUT}, " +
            "for example ${RecordFlagNames.OUTPUT} demo.gif."

    fun framesIsFile(frames: Path): String =
        "$frames is a file, not a folder. Give a new or empty folder with ${RecordFlagNames.FRAMES}."

    fun unreadableFrames(
        frames: Path,
        reason: String,
    ): String = "Could not read the folder $frames: $reason. Give a folder cdb can read with ${RecordFlagNames.FRAMES}."

    fun framesNotEmpty(folder: Path): String =
        "The folder $folder is not empty. Give a new or empty folder, so the frames of two recordings do not mix."
}
