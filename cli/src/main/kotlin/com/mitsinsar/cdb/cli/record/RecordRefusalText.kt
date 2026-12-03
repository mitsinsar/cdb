package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.DurationText
import java.nio.file.Path

private const val GIF_EXAMPLE = "demo.gif"

internal class RecordRefusalText(
    private val names: RecordNames,
) {
    val oneOutput: String get() = "Give exactly one of ${names.output} and ${names.frames}."
    val notAGif: String
        get() =
            "cdb record writes GIF files, so ${names.output} needs a name ending in .gif, such as demo.gif. " +
                "For other formats, record PNG frames with ${names.frames}."

    fun fpsOutOfRange(
        fps: Int,
        range: IntRange,
    ): String = "${names.fps} needs a frame rate from ${range.first} to ${range.last}, not $fps."

    fun timeoutOutOfRange(maxMs: Long): String =
        "${names.timeout} needs a duration above 0 and at most ${DurationText.inLargestUnit(maxMs)}."

    fun outputIsFolder(path: Path): String =
        "$path is a folder. Give a GIF file with ${names.output}, for example ${names.example.of(
            names.output,
            GIF_EXAMPLE,
        )}."

    fun framesIsFile(frames: Path): String =
        "$frames is a file, not a folder. Give a new or empty folder with ${names.frames}."

    fun unreadableFrames(
        frames: Path,
        reason: String,
    ): String = "Could not read the folder $frames: $reason. Give a folder cdb can read with ${names.frames}."

    fun framesNotEmpty(folder: Path): String =
        "The folder $folder is not empty. Give a new or empty folder, so the frames of two recordings do not mix."
}
