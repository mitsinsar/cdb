package dev.cdb.cli.discovery

import dev.cdb.cli.portFilePath
import dev.cdb.cli.samplePortFile
import dev.cdb.cli.writePortFile
import dev.cdb.protocol.discovery.PortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class AppDirectoryTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")

    @Test
    fun `reads every port file whose process is alive in pid order`() {
        writePortFile(home, mail)
        writePortFile(home, notes)

        val apps = AppDirectory(home) { true }.readLiveApps()

        assertEquals(listOf(notes, mail), apps)
    }

    @Test
    fun `ignores port files whose process is gone`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val apps = AppDirectory(home) { pid -> pid != notes.pid }.readLiveApps()

        assertEquals(listOf(mail), apps)
    }

    @Test
    fun `deletes port files whose process is gone`() {
        writePortFile(home, notes)

        AppDirectory(home) { false }.readLiveApps()

        assertFalse(Files.exists(portFilePath(home, notes)))
    }

    @Test
    fun `deletes the port file of a stale app`() {
        writePortFile(home, notes)

        AppDirectory(home) { true }.removeStale(notes)

        assertFalse(Files.exists(portFilePath(home, notes)))
    }

    @Test
    fun `returns no apps when the cdb home has no apps folder`() {
        val apps = AppDirectory(home) { true }.readLiveApps()

        assertEquals(emptyList<PortFile>(), apps)
    }

    @Test
    fun `ignores a port file that is not valid`() {
        writePortFile(home, notes)
        Files.writeString(portFilePath(home, mail), "not json")

        val apps = AppDirectory(home) { true }.readLiveApps()

        assertEquals(listOf(notes), apps)
        assertTrue(Files.exists(portFilePath(home, mail)))
    }
}
