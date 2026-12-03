package com.mitsinsar.cdb.cli.record

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class FrameFolderSinkTest {
    @TempDir
    lateinit var folder: Path

    private val first = solidPng(20, 10, 0xFFFF0000.toInt())
    private val second = solidPng(20, 10, 0xFF00FF00.toInt())

    @Test
    fun `writes numbered png files unchanged`() {
        val sink = FrameFolderSink(folder)

        sink.write(KeptFrame(first, 2.0, 100))
        sink.write(KeptFrame(second, 2.0, 100))
        val written = sink.finish()

        assertEquals(folder, written)
        assertArrayEquals(first, Files.readAllBytes(folder.resolve("frame-00001.png")))
        assertArrayEquals(second, Files.readAllBytes(folder.resolve("frame-00002.png")))
        assertEquals(20 to 10, sink.frameWidth to sink.frameHeight)
    }

    @Test
    fun `creates a missing folder`() {
        val frames = folder.resolve("new").resolve("frames")
        val sink = FrameFolderSink(frames)

        sink.write(KeptFrame(first, 2.0, 100))

        assertArrayEquals(first, Files.readAllBytes(frames.resolve("frame-00001.png")))
    }
}
