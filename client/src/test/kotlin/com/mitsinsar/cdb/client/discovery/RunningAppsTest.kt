package com.mitsinsar.cdb.client.discovery

import com.mitsinsar.cdb.client.ignoreWarning
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class RunningAppsTest {
    @TempDir
    lateinit var home: Path

    @Test
    fun `counts the port files it removes when listing running apps`() {
        val notes = samplePortFile(pid = 101, name = "Notes")
        val mail = samplePortFile(pid = 202, name = "Mail")
        writePortFile(home, notes)
        writePortFile(home, mail)
        val directory = AppDirectory(home, isAlive = { pid -> pid == mail.pid }, warn = ignoreWarning)

        val running = readRunningApps(directory)

        assertEquals(RunningApps.Listed(listOf(mail), removedCount = 1), running)
    }
}
