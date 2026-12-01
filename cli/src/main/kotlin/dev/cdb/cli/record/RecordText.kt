package dev.cdb.cli.record

import java.nio.file.Path

internal object RecordText {
    const val FRAME_NOT_PNG = "the app sent a frame that is not a PNG image"
    const val NO_FRAMES = "no frame was recorded"

    fun unwritable(
        path: Path,
        reason: String,
    ): String = "Could not write the recording to $path: $reason"
}
