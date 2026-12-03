package com.mitsinsar.cdb.cli.record

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import javax.imageio.ImageReader
import javax.imageio.metadata.IIOMetadataNode

class GifSinkTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun `writes a looping gif with each frame's delay`() {
        val target = folder.resolve("demo.gif")
        val sink = GifSink(target)

        listOf(100L to 0xFFFF0000.toInt(), 250L to 0xFF00FF00.toInt(), 30L to 0xFF0000FF.toInt())
            .forEach { (durationMs, colour) -> sink.write(KeptFrame(solidPng(20, 10, colour), 2.0, durationMs)) }
        sink.finish()

        val reader = gifReaderOf(target)
        assertEquals(3, reader.getNumImages(true))
        assertEquals(
            listOf("10", "25", "3"),
            (0 until 3).map { index ->
                controlOf(reader, index).getAttribute("delayTime")
            },
        )
        val loop = extensionOf(reader, "ApplicationExtension")
        assertEquals("NETSCAPE", loop.getAttribute("applicationID"))
        assertArrayEquals(byteArrayOf(1, 0, 0), loop.userObject as ByteArray)
        assertEquals(10 to 5, sink.frameWidth to sink.frameHeight)
    }

    @Test
    fun `replaces an existing file only when finished`() {
        val target = Files.write(folder.resolve("demo.gif"), byteArrayOf(1, 2, 3))
        val sink = GifSink(target)

        sink.write(KeptFrame(solidPng(20, 10, 0xFFFF0000.toInt()), 2.0, 100))

        assertArrayEquals(byteArrayOf(1, 2, 3), Files.readAllBytes(target))
        sink.finish()
        assertEquals(1, gifReaderOf(target).getNumImages(true))
    }

    @Test
    fun `writes to a temporary file named for cdb`() {
        val target = folder.resolve("demo.gif")
        val sink = GifSink(target)

        sink.write(KeptFrame(solidPng(20, 10, 0xFFFF0000.toInt()), 2.0, 100))

        val temporary = Files.list(folder).use { paths -> paths.map { path -> path.fileName.toString() }.toList() }
        sink.finish()
        assertEquals(1, temporary.size)
        assertTrue(Regex("""\.cdb-[0-9a-f-]+\.tmp""").matches(temporary.single()), "Temporary: $temporary")
    }

    @Test
    fun `creates no temporary file for a frame written after it was abandoned`() {
        val sink = GifSink(folder.resolve("demo.gif"))
        sink.abandon()

        assertThrows<IOException> { sink.write(KeptFrame(solidPng(20, 10, 0xFFFF0000.toInt()), 2.0, 100)) }

        assertEquals(0L, Files.list(folder).use { paths -> paths.count() })
    }

    private fun gifReaderOf(path: Path): ImageReader {
        val reader = ImageIO.getImageReadersByFormatName("gif").next()
        reader.input = ImageIO.createImageInputStream(path.toFile())
        return reader
    }

    private fun controlOf(
        reader: ImageReader,
        index: Int,
    ): IIOMetadataNode = childNamed(treeOf(reader, index), "GraphicControlExtension")

    private fun extensionOf(
        reader: ImageReader,
        name: String,
    ): IIOMetadataNode = childNamed(childNamed(treeOf(reader, 0), "ApplicationExtensions"), name)

    private fun treeOf(
        reader: ImageReader,
        index: Int,
    ): IIOMetadataNode {
        val metadata = reader.getImageMetadata(index)
        return metadata.getAsTree(metadata.nativeMetadataFormatName) as IIOMetadataNode
    }

    private fun childNamed(
        node: IIOMetadataNode,
        name: String,
    ): IIOMetadataNode = node.getElementsByTagName(name).item(0) as IIOMetadataNode
}
