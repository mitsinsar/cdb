package com.mitsinsar.cdb.cli.attach

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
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

private const val NOTES_PID = 101L

internal class AttachCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = NOTES_PID, name = "Notes")
    private val notesLabel = CliText.appLabel("Notes", NOTES_PID)
    private val notesJvm = attachableJvmOf(NOTES_PID, "com.example.Notes")

    @Test
    fun `prints the attached app`() {
        val result = run(listOf("attach", "Notes"), loadingNotes())

        assertEquals(0, result.statusCode)
        assertEquals("Attached to $notesLabel.\n", result.stdout)
    }

    @Test
    fun `prints already attached and exits 0`() {
        writePortFile(home, notes)

        val result = run(listOf("attach", "Notes"), FakeJvmAttach(listOf(notesJvm)))

        assertEquals(0, result.statusCode)
        assertEquals("$notesLabel already has the cdb agent.\n", result.stdout)
    }

    @Test
    fun `prints json with alreadyAttached`() {
        val attached = run(listOf("attach", "Notes", "--json"), loadingNotes())
        val already = run(listOf("attach", "Notes", "--json"), FakeJvmAttach(listOf(notesJvm)))

        val expected = """{"name":"Notes","pid":101,"agentVersion":"0.1.0","alreadyAttached":%s}""" + "\n"
        assertEquals(expected.format("false"), attached.stdout)
        assertEquals(expected.format("true"), already.stdout)
    }

    @Test
    fun `takes the app from -a`() {
        val result = run(listOf("attach", "-a", "Notes"), loadingNotes())

        assertEquals("Attached to $notesLabel.\n", result.stdout)
    }

    @Test
    fun `refuses an app given twice`() {
        val result = run(listOf("attach", "Notes", "-a", "Notes"), FakeJvmAttach(listOf(notesJvm)))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(AttachText.BOTH_APP_FORMS), "Stderr: ${result.stderr}")
    }

    @Test
    fun `lists attachable JVMs when no app is given`() {
        val jvms = listOf(notesJvm, attachableJvmOf(pid = 202, displayName = "com.example.Mail"))

        val result = run(listOf("attach"), FakeJvmAttach(jvms))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(AttachTargetText.noApp(jvmLabelsOf(jvms))), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits 3 with the refusal on stderr`() {
        val refused = FakeJvmAttach(listOf(notesJvm)) { LoadOutcome.Refused(AttachRefusal.DynamicLoadingDisabled) }

        val result = run(listOf("attach", "Notes"), refused)

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertEquals("", result.stdout)
        assertTrue(result.stderr.contains("-XX:+EnableDynamicAgentLoading"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `shows help with an example and the JDK warning note`() {
        val result = run(listOf("attach", "--help"), FakeJvmAttach())

        assertTrue(result.stdout.contains(AttachText.HELP), "Stdout: ${result.stdout}")
        assertTrue(result.stdout.contains(AttachText.EXAMPLE), "Stdout: ${result.stdout}")
        assertTrue(result.stdout.contains("-XX:+EnableDynamicAgentLoading"), "Stdout: ${result.stdout}")
    }

    @Test
    fun `describes the app option as the JVM to attach to`() {
        val result = run(listOf("attach", "--help"), FakeJvmAttach())

        assertTrue(result.stdout.contains(AttachText.APP_OPTION_HELP), "Stdout: ${result.stdout}")
        assertFalse(result.stdout.contains(CliText.APP_OPTION_HELP), "Stdout: ${result.stdout}")
    }

    private fun loadingNotes(): FakeJvmAttach = FakeJvmAttach(listOf(notesJvm)) { writeLoaded(notes) }

    private fun writeLoaded(portFile: PortFile): LoadOutcome {
        writePortFile(home, portFile)
        return LoadOutcome.Loaded
    }

    private fun run(
        arguments: List<String>,
        jvmAttach: FakeJvmAttach,
    ): CliktCommandTestResult {
        val agent = Files.createTempFile(home, "cdb-agent", ".jar")
        val tools = attachToolsOf(jvmAttach, FakeClock())
        val command =
            CdbCommand().subcommands(
                AttachCommand(allAliveAppDirectory(home), tools, AttachCommandSetup(agent, isStderrTerminal = false)),
            )
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }
}
