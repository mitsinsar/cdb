package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.screenshot.PngWrite
import com.mitsinsar.cdb.cli.screenshot.absolutePathOf
import com.mitsinsar.cdb.cli.screenshot.readPng
import com.mitsinsar.cdb.cli.screenshot.writePng
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

private const val FRAME_FILE_NAME = "frame-%05d.png"

internal class FrameFolderSink(
    private val folder: Path,
) : FrameSink {
    private var writtenCount = 0
    private var size: CanvasSize? = null

    override val path: Path get() = absolutePathOf(folder)
    override val frameWidth: Int get() = size?.width ?: 0
    override val frameHeight: Int get() = size?.height ?: 0

    override fun write(frame: KeptFrame) {
        if (size == null) size = sizeOf(frame.png)
        if (writtenCount == 0) Files.createDirectories(folder)
        val path = folder.resolve(String.format(Locale.ROOT, FRAME_FILE_NAME, writtenCount + 1))
        when (val write = writePng(frame.png, path)) {
            is PngWrite.Written -> writtenCount += 1
            is PngWrite.Failed -> throw IOException(write.reason)
        }
    }

    override fun finish(): Path = absolutePathOf(folder)

    override fun abandon() = Unit
}

private fun sizeOf(png: ByteArray): CanvasSize {
    val image = readPng(png) ?: throw IOException(RecordText.FRAME_NOT_PNG)
    return CanvasSize(image.width, image.height)
}
