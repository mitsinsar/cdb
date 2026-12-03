package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.client.samplePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.nio.file.attribute.PosixFilePermissions
import java.time.Instant

class FileMarkStoreTest {
    @TempDir
    lateinit var home: Path

    private val app = samplePortFile(pid = 4812, name = "SampleAppKt")

    private fun store() = FileMarkStore(home) { Instant.parse("2026-12-01T10:00:00Z") }

    private fun markFile(): Path = home.resolve("marks").resolve("4812.json")

    @Test
    fun `writes a file only its owner can read`() {
        assumeTrue("posix" in FileSystems.getDefault().supportedFileAttributeViews())

        store().save(app, sampleMarkSet())

        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(markFile())))
    }

    @Test
    fun `loads what it saved`() {
        store().save(app, sampleMarkSet())

        val loaded = store().load(app)

        assertEquals(StoredMarks.Found(sampleMarkSet()), loaded)
    }

    @Test
    fun `loads nothing for another process with the same pid`() {
        store().save(app, sampleMarkSet())

        val loaded = store().load(app.copy(startedAt = "2026-12-01T11:00:00Z"))

        assertEquals(StoredMarks.None, loaded)
    }

    @Test
    fun `loads nothing when no file exists`() {
        val loaded = store().load(app)

        assertEquals(StoredMarks.None, loaded)
    }

    @Test
    fun `reports an unreadable file`() {
        Files.createDirectories(markFile().parent)
        Files.writeString(markFile(), "{not json")

        val loaded = store().load(app) as StoredMarks.Unreadable

        assertEquals(markFile().toString(), loaded.location)
        assertTrue(loaded.reason.contains("not valid JSON"))
    }

    @Test
    fun `leaves only the mark file in its folder`() {
        store().save(app, sampleMarkSet(name = "Save"))

        store().save(app, sampleMarkSet(name = "Saved"))

        assertEquals(listOf(markFile()), Files.list(markFile().parent).use { paths -> paths.toList() })
    }

    @Test
    fun `removes a temporary file a killed save left behind`() {
        val stray = temporaryFileModifiedAt("2026-12-01T09:00:00Z")

        store().save(app, sampleMarkSet())

        assertFalse(Files.exists(stray))
    }

    @Test
    fun `keeps a temporary file another save may still be writing`() {
        val recent = temporaryFileModifiedAt("2026-12-01T09:59:50Z")

        store().save(app, sampleMarkSet())

        assertTrue(Files.exists(recent))
    }

    @Test
    fun `replaces the previous numbers`() {
        store().save(app, sampleMarkSet(name = "Save"))

        store().save(app, sampleMarkSet(name = "Saved"))

        assertEquals(StoredMarks.Found(sampleMarkSet(name = "Saved")), store().load(app))
    }

    @Test
    fun `loads nothing after it forgot the numbers`() {
        store().save(app, sampleMarkSet())

        store().forget(app)

        assertEquals(StoredMarks.None, store().load(app))
    }

    @Test
    fun `does nothing when it forgets numbers it never saved`() {
        store().forget(app)

        assertEquals(StoredMarks.None, store().load(app))
    }

    private fun temporaryFileModifiedAt(time: String): Path {
        val temporary = home.resolve("marks").resolve(".marks-stray.tmp")
        Files.createDirectories(temporary.parent)
        Files.writeString(temporary, "{")
        Files.setLastModifiedTime(temporary, FileTime.from(Instant.parse(time)))
        return temporary
    }
}
