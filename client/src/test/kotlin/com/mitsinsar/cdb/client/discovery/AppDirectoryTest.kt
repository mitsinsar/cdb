package com.mitsinsar.cdb.client.discovery

import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.ignoreWarning
import com.mitsinsar.cdb.client.portFilePath
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.discovery.PortFile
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

        val apps = allAliveAppDirectory(home).readLiveApps()

        assertEquals(listOf(notes, mail), apps)
    }

    @Test
    fun `ignores port files whose process is gone`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val apps = AppDirectory(home, isAlive = { pid -> pid != notes.pid }, warn = ignoreWarning).readLiveApps()

        assertEquals(listOf(mail), apps)
    }

    @Test
    fun `deletes port files whose process is gone`() {
        writePortFile(home, notes)

        AppDirectory(home, isAlive = { false }, warn = ignoreWarning).readLiveApps()

        assertFalse(Files.exists(portFilePath(home, notes)))
    }

    @Test
    fun `counts the port files it removes when their process is gone`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val swept = AppDirectory(home, isAlive = { pid -> pid != notes.pid }, warn = ignoreWarning).sweepApps()

        assertEquals(SweptApps(live = listOf(mail), removedCount = 1), swept)
    }

    @Test
    fun `deletes the port file of a stale app`() {
        writePortFile(home, notes)

        allAliveAppDirectory(home).removeStale(notes)

        assertFalse(Files.exists(portFilePath(home, notes)))
    }

    @Test
    fun `returns no apps when the cdb home has no apps folder`() {
        val apps = allAliveAppDirectory(home).readLiveApps()

        assertEquals(emptyList<PortFile>(), apps)
    }

    @Test
    fun `ignores a port file that is not valid`() {
        writePortFile(home, notes)
        Files.writeString(portFilePath(home, mail), "not json")

        val apps = allAliveAppDirectory(home).readLiveApps()

        assertEquals(listOf(notes), apps)
        assertTrue(Files.exists(portFilePath(home, mail)))
    }

    @Test
    fun `warns naming a port file that cannot be decoded`() {
        writePortFile(home, notes)
        Files.writeString(portFilePath(home, mail), "not json")
        val warnings = mutableListOf<String>()

        AppDirectory(home, isAlive = { true }, warn = warnings::add).readLiveApps()

        assertEquals(1, warnings.size)
        assertTrue(warnings.single().contains(portFilePath(home, mail).toString()), warnings.single())
    }

    @Test
    fun `skips with a warning a port file whose port is out of range`() {
        writePortFile(home, notes)
        writePortFile(home, mail.copy(port = 70_000))
        val warnings = mutableListOf<String>()

        val apps = AppDirectory(home, isAlive = { true }, warn = warnings::add).readLiveApps()

        assertEquals(listOf(notes), apps)
        assertTrue(warnings.single().contains("port"), warnings.single())
    }

    @Test
    fun `does not warn when every port file can be decoded`() {
        writePortFile(home, notes)
        val warnings = mutableListOf<String>()

        AppDirectory(home, isAlive = { true }, warn = warnings::add).readLiveApps()

        assertEquals(emptyList<String>(), warnings)
    }
}
