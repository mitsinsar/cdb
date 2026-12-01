package dev.cdb.cli.launchrecord

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

class LaunchRecordStoreTest {
    @TempDir
    lateinit var home: Path

    private val warnings = mutableListOf<String>()

    private fun store() = LaunchRecordStore(home, warnings::add)

    @Test
    fun `writes a record only its owner can read`() {
        assumeTrue("posix" in FileSystems.getDefault().supportedFileAttributeViews())
        val store = store()

        store.write(sampleRecord(launchId = "launch-1"))

        val permissions = Files.getPosixFilePermissions(store.pathOf("launch-1"))
        assertEquals("rw-------", PosixFilePermissions.toString(permissions))
    }

    @Test
    fun `reads back a record it wrote`() {
        val store = store()
        store.write(sampleRecord(launchId = "launch-1"))

        assertEquals(sampleRecord(launchId = "launch-1"), store.read("launch-1"))
    }

    @Test
    fun `lists records newest first`() {
        val store = store()
        store.write(sampleRecord(launchId = "old").copy(startedAt = "2026-12-01T09:00:00Z"))
        store.write(sampleRecord(launchId = "new").copy(startedAt = "2026-12-01T11:00:00Z"))
        store.write(sampleRecord(launchId = "middle").copy(startedAt = "2026-12-01T10:00:00Z"))

        assertEquals(listOf("new", "middle", "old"), store.list().map { record -> record.launchId })
    }

    @Test
    fun `lists nothing before any launch was recorded`() {
        assertEquals(emptyList<LaunchRecord>(), store().list())
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun `skips and reports an unreadable record`() {
        val store = store()
        store.write(sampleRecord(launchId = "good"))
        Files.writeString(store.pathOf("broken"), "{not json")

        val listed = store.list()

        assertEquals(listOf("good"), listed.map { record -> record.launchId })
        assertEquals(1, warnings.size)
        assertTrue(
            warnings.single().startsWith("Skipped the launch record ${store.pathOf("broken")}: "),
            warnings.single(),
        )
    }

    @Test
    fun `refuses a launch id that is a path`() {
        assertThrows(IllegalArgumentException::class.java) { store().pathOf("../outside") }
    }

    @Test
    fun `deletes a record`() {
        val store = store()
        store.write(sampleRecord(launchId = "launch-1"))

        store.delete("launch-1")

        assertFalse(Files.exists(store.pathOf("launch-1")))
        assertNull(store.read("launch-1"))
    }

    @Test
    fun `reads nothing for an unknown launch id`() {
        assertNull(store().read("nope"))
    }
}
