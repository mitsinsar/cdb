package com.mitsinsar.cdb.cli.devices

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.assumePosixFileSystem
import com.mitsinsar.cdb.cli.discovery.AppInfo
import com.mitsinsar.cdb.cli.discovery.LiveApp
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.cli.selection.START_AN_APP
import com.mitsinsar.cdb.cli.selection.noDiagnosis
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.discovery.DiscoveryText
import com.mitsinsar.cdb.client.discovery.SweptApps
import com.mitsinsar.cdb.client.portFilePath
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

class DevicesCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")

    @Test
    fun `lists the apps that answer`() {
        writePortFile(home, notes)

        val result = run(listOf("devices")) { portFile -> ProbeResult.Alive(known(portFile)) }

        assertEquals(0, result.statusCode)
        assertEquals("Notes  pid 101  3 windows  v0.1.0\n", result.stdout)
    }

    @Test
    fun `lists devices as json when asked`() {
        writePortFile(home, notes)

        val result = run(listOf("--json", "devices")) { portFile -> ProbeResult.Alive(known(portFile)) }

        assertEquals("""[{"name":"Notes","pid":101,"windowCount":3,"agentVersion":"0.1.0"}]""" + "\n", result.stdout)
    }

    @Test
    fun `removes an app that cannot be reached and lists the rest`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val result =
            run(listOf("devices")) { portFile ->
                if (portFile == notes) ProbeResult.Stale(portFile) else ProbeResult.Alive(known(portFile))
            }

        assertEquals("Mail  pid 202  3 windows  v0.1.0\n", result.stdout)
        assertFalse(Files.exists(portFilePath(home, notes)))
    }

    @Test
    fun `keeps an app that answers with an error`() {
        writePortFile(home, notes)

        val result =
            run(listOf("devices")) { portFile -> ProbeResult.Alive(LiveApp(portFile, AppInfo.Unknown)) }

        assertEquals("Notes  pid 101  ? windows  v0.1.0\n", result.stdout)
        assertTrue(Files.exists(portFilePath(home, notes)))
    }

    @Test
    fun `exits 3 and names the cdb home when no app is running`() {
        val result = run(listOf("devices")) { portFile -> ProbeResult.Stale(portFile) }

        assertEquals(3, result.statusCode)
        assertEquals("", result.stdout)
        assertTrue(result.stderr.contains(home.toString()))
    }

    @Test
    fun `lists devices as json when the flag follows the subcommand`() {
        writePortFile(home, notes)

        val result = run(listOf("devices", "--json")) { portFile -> ProbeResult.Alive(known(portFile)) }

        assertEquals("""[{"name":"Notes","pid":101,"windowCount":3,"agentVersion":"0.1.0"}]""" + "\n", result.stdout)
    }

    @Test
    fun `accepts the app option after the subcommand`() {
        writePortFile(home, notes)

        val result = run(listOf("devices", "-a", "Notes")) { portFile -> ProbeResult.Alive(known(portFile)) }

        assertEquals(0, result.statusCode)
    }

    @Test
    fun `prints an empty json list and exits 3 when no app is running`() {
        val result = run(listOf("devices", "--json")) { portFile -> ProbeResult.Stale(portFile) }

        assertEquals(3, result.statusCode)
        assertEquals("[]\n", result.stdout)
    }

    @Test
    fun `prints the diagnosis on stderr when no app is running`() {
        val result =
            runDiagnosing(listOf("devices", "--json"), { _ -> listOf(START_AN_APP) }) { portFile ->
                ProbeResult.Stale(portFile)
            }

        assertEquals(3, result.statusCode)
        assertEquals("[]\n", result.stdout)
        assertEquals(DiscoveryText.noAppRunning(home) + "\n" + START_AN_APP.message + "\n", result.stderr)
    }

    @Test
    fun `counts the port files of apps it cannot reach in the diagnosis`() {
        writePortFile(home, notes)
        val diagnosed = mutableListOf<SweptApps>()
        val recordSweep: DiagnoseNoApp = { swept ->
            diagnosed.add(swept)
            emptyList()
        }

        runDiagnosing(listOf("devices"), recordSweep) { portFile -> ProbeResult.Stale(portFile) }

        assertEquals(listOf(SweptApps(emptyList(), removedCount = 1)), diagnosed)
    }

    @Test
    fun `keeps an app that did not answer and warns on stderr`() {
        writePortFile(home, notes)

        val result =
            run(listOf("devices")) { portFile ->
                ProbeResult.Unresponsive(LiveApp(portFile, AppInfo.Unknown), "Read timed out")
            }

        assertEquals("Notes  pid 101  ? windows  v0.1.0\n", result.stdout)
        assertTrue(result.stderr.contains("Notes (pid 101) did not answer: Read timed out"))
        assertTrue(Files.exists(portFilePath(home, notes)))
    }

    @Test
    fun `exits 3 and names the cdb home when the apps folder cannot be listed`() {
        assumePosixFileSystem()
        writePortFile(home, notes)
        val appsDirectory = PortFileLocation.appsDirectory(home)
        Files.setPosixFilePermissions(appsDirectory, emptySet())

        val result = run(listOf("devices")) { portFile -> ProbeResult.Alive(known(portFile)) }

        Files.setPosixFilePermissions(appsDirectory, PosixFilePermissions.fromString("rwx------"))
        assertEquals(3, result.statusCode)
        assertTrue(result.stderr.contains("Could not read the apps folder in $home"))
    }

    private fun run(
        arguments: List<String>,
        probe: (PortFile) -> ProbeResult,
    ) = runDiagnosing(arguments, noDiagnosis, probe)

    private fun runDiagnosing(
        arguments: List<String>,
        diagnoseNoApp: DiagnoseNoApp,
        probe: (PortFile) -> ProbeResult,
    ) = CdbCommand().subcommands(DevicesCommand(allAliveAppDirectory(home), probe, diagnoseNoApp)).test(arguments)

    private fun known(portFile: PortFile) = LiveApp(portFile, AppInfo.Known(portFile.agentVersion, windowCount = 3))
}
