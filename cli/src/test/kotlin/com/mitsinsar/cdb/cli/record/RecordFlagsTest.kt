package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.assumePosixFileSystem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

class RecordFlagsTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun `needs exactly one output`() {
        val neither = chooseRecord(flags(gif = null, frames = null), CLI_RECORD_NAMES)
        val both =
            chooseRecord(flags(gif = folder.resolve("demo.gif"), frames = folder.resolve("frames")), CLI_RECORD_NAMES)

        val expected = RecordChoice.Invalid("Give exactly one of -o and --frames.")
        assertEquals(listOf(expected, expected), listOf(neither, both))
    }

    @Test
    fun `refuses a file that is not a gif`() {
        val choice = chooseRecord(flags(gif = folder.resolve("demo.mp4")), CLI_RECORD_NAMES)

        val expected =
            "cdb record writes GIF files, so -o needs a name ending in .gif, such as demo.gif. " +
                "For other formats, record PNG frames with --frames."
        assertEquals(RecordChoice.Invalid(expected), choice)
    }

    @Test
    fun `refuses an output that is a folder`() {
        val existing = Files.createDirectory(folder.resolve("out.gif"))

        val choice = chooseRecord(flags(gif = existing), CLI_RECORD_NAMES)

        val expected = "$existing is a folder. Give a GIF file with -o, for example -o demo.gif."
        assertEquals(RecordChoice.Invalid(expected), choice)
    }

    @Test
    fun `refuses a frames folder that is not empty`() {
        val frames = Files.createDirectory(folder.resolve("frames"))
        Files.writeString(frames.resolve("frame-00001.png"), "old")

        val choice = chooseRecord(flags(gif = null, frames = frames), CLI_RECORD_NAMES)

        val expected =
            "The folder $frames is not empty. Give a new or empty folder, so the frames of two recordings do not mix."
        assertEquals(RecordChoice.Invalid(expected), choice)
    }

    @Test
    fun `refuses a frames path that is a file`() {
        val file = Files.writeString(folder.resolve("notes.txt"), "notes")

        val choice = chooseRecord(flags(gif = null, frames = file), CLI_RECORD_NAMES)

        val expected = "$file is a file, not a folder. Give a new or empty folder with --frames."
        assertEquals(RecordChoice.Invalid(expected), choice)
    }

    @Test
    fun `refuses a frames folder it cannot read`() {
        assumePosixFileSystem()
        val frames = Files.createDirectory(folder.resolve("frames"))
        Files.setPosixFilePermissions(frames, PosixFilePermissions.fromString("---------"))

        val choice = chooseRecord(flags(gif = null, frames = frames), CLI_RECORD_NAMES)

        Files.setPosixFilePermissions(frames, PosixFilePermissions.fromString("rwx------"))
        val expected =
            "Could not read the folder $frames: AccessDeniedException. Give a folder cdb can read with --frames."
        assertEquals(RecordChoice.Invalid(expected), choice)
    }

    @Test
    fun `refuses a frame rate over thirty`() {
        val choice = chooseRecord(flags(gif = folder.resolve("demo.gif")).copy(fps = 31), CLI_RECORD_NAMES)

        assertEquals(RecordChoice.Invalid("--fps needs a frame rate from 1 to 30, not 31."), choice)
    }

    @Test
    fun `refuses a timeout over ten minutes`() {
        val choice = chooseRecord(flags(gif = folder.resolve("demo.gif")).copy(timeoutMs = 600_001), CLI_RECORD_NAMES)

        assertEquals(RecordChoice.Invalid("--timeout needs a duration above 0 and at most 10m."), choice)
    }

    private fun flags(
        gif: Path?,
        frames: Path? = null,
    ): RecordFlagValues = RecordFlagValues(gif, frames, null, RECORD_DEFAULT_FPS, RECORD_DEFAULT_TIMEOUT_MS)
}
