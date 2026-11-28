package dev.cdb.cli.discovery

import dev.cdb.cli.samplePortFile
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.discovery.PortFileCodec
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
        write(mail)
        write(notes)

        val apps = AppDirectory(home) { true }.readLiveApps()

        assertEquals(listOf(notes, mail), apps)
    }

    @Test
    fun `ignores port files whose process is gone`() {
        write(notes)
        write(mail)

        val apps = AppDirectory(home) { pid -> pid != notes.pid }.readLiveApps()

        assertEquals(listOf(mail), apps)
    }

    @Test
    fun `deletes port files whose process is gone`() {
        write(notes)

        AppDirectory(home) { false }.readLiveApps()

        assertFalse(Files.exists(portFilePath(notes)))
    }

    @Test
    fun `deletes the port file of a stale app`() {
        write(notes)

        AppDirectory(home) { true }.removeStale(notes)

        assertFalse(Files.exists(portFilePath(notes)))
    }

    @Test
    fun `returns no apps when the cdb home has no apps folder`() {
        val apps = AppDirectory(home) { true }.readLiveApps()

        assertEquals(emptyList<PortFile>(), apps)
    }

    @Test
    fun `ignores a port file that is not valid`() {
        write(notes)
        Files.writeString(portFilePath(mail), "not json")

        val apps = AppDirectory(home) { true }.readLiveApps()

        assertEquals(listOf(notes), apps)
        assertTrue(Files.exists(portFilePath(mail)))
    }

    private fun portFilePath(portFile: PortFile): Path = home.resolve("apps").resolve("${portFile.pid}.json")

    private fun write(portFile: PortFile) {
        Files.createDirectories(home.resolve("apps"))
        Files.writeString(portFilePath(portFile), PortFileCodec.encode(portFile))
    }
}
