package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.assumePosixFileSystem
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

private val png = byteArrayOf(1, 2, 3, 4)

class ScreenshotWriterTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun `replaces an existing file and leaves no temporary file`() {
        val output = Files.write(folder.resolve("shot.png"), byteArrayOf(9))

        val write = writePng(png, output)

        assertEquals(PngWrite.Written(output.toAbsolutePath().normalize()), write)
        assertArrayEquals(png, Files.readAllBytes(output))
        assertEquals(listOf("shot.png"), folder.listDirectoryEntries().map { entry -> entry.name })
    }

    @Test
    fun `gives a new file the permissions any new file in the folder gets`() {
        assumePosixFileSystem()
        val reference = Files.createFile(folder.resolve("reference.png"))
        val output = folder.resolve("shot.png")

        writePng(png, output)

        assertEquals(Files.getPosixFilePermissions(reference), Files.getPosixFilePermissions(output))
    }

    @Test
    fun `keeps the permissions of the file it replaces`() {
        assumePosixFileSystem()
        val output = Files.write(folder.resolve("shot.png"), byteArrayOf(9))
        Files.setPosixFilePermissions(output, PosixFilePermissions.fromString("rw-rw----"))

        writePng(png, output)

        assertEquals("rw-rw----", PosixFilePermissions.toString(Files.getPosixFilePermissions(output)))
    }

    @Test
    fun `leaves no partial or temporary file when the png cannot be put in place`() {
        val blocked = Files.createDirectory(folder.resolve("shot.png"))
        Files.write(blocked.resolve("keep.txt"), byteArrayOf(7))

        val write = writePng(png, blocked)

        assertInstanceOf(PngWrite.Failed::class.java, write)
        assertEquals(listOf("shot.png"), folder.listDirectoryEntries().map { entry -> entry.name })
        assertEquals(listOf("keep.txt"), blocked.listDirectoryEntries().map { entry -> entry.name })
    }
}
