package com.mitsinsar.cdb.cli.record

import java.nio.file.Path

internal interface FrameSink {
    /** Fails with an IOException when the frame cannot be decoded or written. */
    fun write(frame: KeptFrame)

    /** Closes the recording and moves it into place; fails with an IOException when it cannot. */
    fun finish(): Path

    /** Removes what an unfinished recording left behind. Called from the shutdown hook while a write may still run. */
    fun abandon()

    val path: Path
    val frameWidth: Int
    val frameHeight: Int
}

internal fun sinkFor(output: RecordOutput): FrameSink =
    when (output) {
        is RecordOutput.Gif -> GifSink(output.path)
        is RecordOutput.Frames -> FrameFolderSink(output.folder)
    }
