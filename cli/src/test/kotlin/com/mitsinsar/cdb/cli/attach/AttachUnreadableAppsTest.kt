package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.assumePosixFileSystem
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

private const val TIMEOUT_MS = 1_000L
private const val NOTES_PID = 101L
private const val OWNER_ALL = "rwx------"

internal class AttachUnreadableAppsTest {
    @TempDir
    lateinit var home: Path

    private val clock = FakeClock()
    private val notes = samplePortFile(pid = NOTES_PID, name = "Notes")
    private val spec = AttachSpec("Notes", Path.of("/nonexistent/cdb-agent.jar"), "{}", TIMEOUT_MS)
    private val apps: Path get() = PortFileLocation.appsDirectory(home)

    @Test
    fun `fails with the apps folder named when it becomes unreadable after the load`() {
        assumePosixFileSystem()
        Files.createDirectories(apps)
        val jvmAttach =
            FakeJvmAttach(listOf(attachableJvmOf(NOTES_PID, "com.example.Notes"))) {
                makeAppsUnreadable()
                LoadOutcome.Loaded
            }

        val result = attach(attachToolsOf(jvmAttach, clock))

        assertUnreadableFailure(result)
    }

    @Test
    fun `fails with the apps folder named when it becomes unreadable while waiting for the agent`() {
        assumePosixFileSystem()
        Files.createDirectories(apps)
        val jvmAttach =
            FakeJvmAttach(listOf(attachableJvmOf(NOTES_PID, "com.example.Notes"))) {
                writePortFile(home, notes)
                LoadOutcome.Loaded
            }
        val silent = { _: PortFile, _: Long ->
            makeAppsUnreadable()
            ClientResult.Refused("not yet")
        }

        val result = attach(attachToolsOf(jvmAttach, clock).copy(askInfo = silent))

        assertUnreadableFailure(result)
    }

    private fun attach(tools: AttachTools): AttachResult {
        try {
            return Attacher(allAliveAppDirectory(home), tools) {}.attach(spec)
        } finally {
            Files.setPosixFilePermissions(apps, PosixFilePermissions.fromString(OWNER_ALL))
        }
    }

    private fun makeAppsUnreadable() {
        Files.setPosixFilePermissions(apps, emptySet())
    }

    private fun assertUnreadableFailure(result: AttachResult) {
        val failed = result as AttachResult.Failed
        assertEquals(ExitCode.NO_APP, failed.failure.exitCode)
        assertTrue(failed.failure.message.contains(home.toString()), failed.failure.message)
    }
}
