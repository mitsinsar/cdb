package dev.cdb.cli.devices

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.AppInfo
import dev.cdb.cli.discovery.LiveApp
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

class DevicesCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")

    @Test
    fun `lists the apps that answer`() {
        write(notes)

        val result = run(listOf("devices")) { portFile -> ProbeResult.Alive(known(portFile)) }

        assertEquals(0, result.statusCode)
        assertEquals("Notes  pid 101  3 windows  v0.1.0\n", result.stdout)
    }

    @Test
    fun `lists devices as json when asked`() {
        write(notes)

        val result = run(listOf("--json", "devices")) { portFile -> ProbeResult.Alive(known(portFile)) }

        assertEquals("""[{"name":"Notes","pid":101,"windows":3,"agentVersion":"0.1.0"}]""" + "\n", result.stdout)
    }

    @Test
    fun `removes an app that cannot be reached and lists the rest`() {
        write(notes)
        write(mail)

        val result =
            run(listOf("devices")) { portFile ->
                if (portFile == notes) ProbeResult.Stale else ProbeResult.Alive(known(portFile))
            }

        assertEquals("Mail  pid 202  3 windows  v0.1.0\n", result.stdout)
        assertFalse(Files.exists(portFilePath(notes)))
    }

    @Test
    fun `keeps an app that answers with an error`() {
        write(notes)

        val result =
            run(listOf("devices")) { portFile -> ProbeResult.Alive(LiveApp(portFile, AppInfo.Unknown)) }

        assertEquals("Notes  pid 101  ? windows  v0.1.0\n", result.stdout)
        assertTrue(Files.exists(portFilePath(notes)))
    }

    @Test
    fun `exits 3 and names the cdb home when no app is running`() {
        val result = run(listOf("devices")) { ProbeResult.Stale }

        assertEquals(3, result.statusCode)
        assertEquals("", result.stdout)
        assertTrue(result.stderr.contains(home.toString()))
    }

    private fun run(
        arguments: List<String>,
        probe: (PortFile) -> ProbeResult,
    ) = CdbCommand().subcommands(DevicesCommand(AppDirectory(home) { true }, probe)).test(arguments)

    private fun known(portFile: PortFile) = LiveApp(portFile, AppInfo.Known(portFile.agentVersion, windowCount = 3))

    private fun portFilePath(portFile: PortFile): Path = home.resolve("apps").resolve("${portFile.pid}.json")

    private fun write(portFile: PortFile) {
        Files.createDirectories(home.resolve("apps"))
        Files.writeString(portFilePath(portFile), PortFileCodec.encode(portFile))
    }
}
