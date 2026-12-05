package com.mitsinsar.cdb.cli.kill

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.KillRefusalText
import com.mitsinsar.cdb.cli.KillText
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.cli.selection.START_AN_APP
import com.mitsinsar.cdb.cli.selection.noDiagnosis
import com.mitsinsar.cdb.cli.stop.AppStopper
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.discovery.DiscoveryText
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

private const val LONG_AGO = "2000-01-01T00:00:00Z"
private const val UNREADABLE_START = "yesterday"

class KillCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val notesLabel = CliText.appLabel(notes.name, notes.pid)
    private val noAgent: (PortFile) -> ClientResult = { ClientResult.Refused("connection refused") }

    @Test
    fun `refuses force with no force`() {
        val result = run(listOf("kill", "--force", "--no-force"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(KillRefusalText.forceWithNoForce(KILL_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `refuses force with a timeout`() {
        val result = run(listOf("kill", "--force", "--timeout", "10s"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(KillRefusalText.forceWithTimeout(KILL_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `refuses all with an app`() {
        val result = run(listOf("kill", "--all", "-a", "Notes"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(KillRefusalText.allWithApp(KILL_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits three when no app is running`() {
        val result = run(listOf("kill", "--all"))

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertTrue(result.stderr.startsWith("No app with the cdb agent is running."), "Stderr: ${result.stderr}")
    }

    @Test
    fun `prints the diagnosis when no app is running`() {
        val result = run(listOf("kill", "--all"), diagnoseNoApp = { _ -> listOf(START_AN_APP) })

        assertEquals(DiscoveryText.noAppRunning(home) + "\n" + START_AN_APP.message + "\n", result.stderr)
    }

    @Test
    fun `removes the port file without signalling when the process started after it`() {
        writePortFile(home, notes.copy(startedAt = LONG_AGO))

        val result = run(listOf("kill", "-a", "Notes"), findProcess = { ProcessHandle.current() })

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertEquals(KillText.staleApp(notesLabel, notes.pid) + "\n", result.stderr)
        assertFalse(Files.exists(portFilePath(home, notes)))
    }

    @Test
    fun `removes the port file of an app whose process is gone`() {
        writePortFile(home, notes)

        val result = run(listOf("kill"), findProcess = { null })

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertEquals(KillText.noProcess(notesLabel, notes.pid) + "\n", result.stderr)
        assertFalse(Files.exists(portFilePath(home, notes)))
    }

    @Test
    fun `keeps the port file of an app it cannot verify`() {
        writePortFile(home, notes.copy(startedAt = UNREADABLE_START))

        val result = run(listOf("kill"), findProcess = { ProcessHandle.current() })

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertEquals(KillText.unverifiable(notesLabel, notes.pid) + "\n", result.stderr)
        assertTrue(Files.exists(portFilePath(home, notes)))
    }

    @Test
    fun `prints an empty json list when it stops nothing`() {
        writePortFile(home, notes)

        val result = run(listOf("kill", "--json"), findProcess = { null })

        assertEquals("[]\n", result.stdout)
    }

    private fun run(
        arguments: List<String>,
        findProcess: (Long) -> ProcessHandle? = { null },
        diagnoseNoApp: DiagnoseNoApp = noDiagnosis,
    ): CliktCommandTestResult {
        val directory = allAliveAppDirectory(home)
        val tools =
            KillTools(
                AppStopper(clock = { 0L }, removePortFile = directory::removeStale),
                findProcess,
                noAgent,
                diagnoseNoApp,
            )
        val command = CdbCommand().subcommands(KillCommand(directory, tools))
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }
}
