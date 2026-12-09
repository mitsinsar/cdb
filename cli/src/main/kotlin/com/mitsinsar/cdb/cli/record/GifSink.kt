package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.screenshot.absolutePathOf
import com.mitsinsar.cdb.cli.screenshot.moveOver
import com.mitsinsar.cdb.cli.screenshot.temporarySiblingOf
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriter
import javax.imageio.stream.ImageOutputStream

private const val GIF_FORMAT = "gif"

internal class GifSink(
    private val target: Path,
) : FrameSink {
    private val openingLock = Any()

    @Volatile
    private var recording: GifRecording? = null
    private var isAbandoned = false
    private var canvas: CanvasSize? = null

    override val path: Path get() = absolutePathOf(target)
    override val frameWidth: Int get() = canvas?.width ?: 0
    override val frameHeight: Int get() = canvas?.height ?: 0

    override fun write(frame: KeptFrame) {
        try {
            writeFrame(frame)
        } catch (error: IOException) {
            discard()
            throw error
        }
    }

    override fun finish(): Path {
        val opened = recording ?: throw IOException(RecordText.NO_FRAMES)
        recording = null
        try {
            opened.end()
            moveOver(opened.temporary, absolutePathOf(target))
        } finally {
            Files.deleteIfExists(opened.temporary)
        }
        return absolutePathOf(target)
    }

    // The shutdown hook abandons while a frame may be opening or writing the temporary file on another thread. Only
    // the stream is closed, so a frame being written fails with an IOException; Windows deletes no open file.
    override fun abandon() {
        synchronized(openingLock) {
            isAbandoned = true
            val opened = recording ?: return
            recording = null
            opened.output.close()
            Files.deleteIfExists(opened.temporary)
        }
    }

    private fun writeFrame(frame: KeptFrame) {
        val image = gifFrameOf(frame.png, frame.scale, canvas)
        val opened = recording ?: open()
        val timing = GifFrameTiming(gifDelayOf(frame.durationMs), isFirst = canvas == null)
        opened.writer.writeToSequence(IIOImage(image, null, gifFrameMetadata(opened.writer, image, timing)), null)
        canvas = CanvasSize(image.width, image.height)
    }

    private fun open(): GifRecording =
        synchronized(openingLock) {
            if (isAbandoned) throw IOException(RecordText.ABANDONED)
            openTemporary()
        }

    private fun openTemporary(): GifRecording {
        val writer = ImageIO.getImageWritersByFormatName(GIF_FORMAT).next()
        val temporary = Files.createFile(temporarySiblingOf(absolutePathOf(target)))
        val output = ImageIO.createImageOutputStream(temporary.toFile())
        writer.output = output
        writer.prepareWriteSequence(null)
        return GifRecording(writer, output, temporary).also { opened -> recording = opened }
    }

    private fun discard() {
        val opened = recording ?: return
        recording = null
        opened.close()
        Files.deleteIfExists(opened.temporary)
    }
}

private class GifRecording(
    val writer: ImageWriter,
    val output: ImageOutputStream,
    val temporary: Path,
) {
    fun end() {
        try {
            writer.endWriteSequence()
        } finally {
            close()
        }
    }

    fun close() {
        writer.dispose()
        output.close()
    }
}
