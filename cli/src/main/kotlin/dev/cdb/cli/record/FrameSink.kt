package dev.cdb.cli.record

import java.nio.file.Path

internal interface FrameSink {
    /** Fails with an IOException when the frame cannot be decoded or written. */
    fun write(frame: KeptFrame)

    /** Closes the recording and moves it into place; fails with an IOException when it cannot. */
    fun finish(): Path

    val path: Path
    val frameWidth: Int
    val frameHeight: Int
}
