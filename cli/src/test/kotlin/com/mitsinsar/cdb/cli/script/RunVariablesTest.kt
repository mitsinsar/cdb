package com.mitsinsar.cdb.cli.script

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.step.NAMED_AFTER_TEXT_START
import com.mitsinsar.cdb.cli.step.SentCommand
import com.mitsinsar.cdb.cli.step.UNKNOWN_TEXT_START
import com.mitsinsar.cdb.client.writePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val SECRET = "zebra-secret-42"
private const val SHOWN_SECRET = "${NAMED_AFTER_TEXT_START}zebra-41"
private const val UNKNOWN_SECRET = "${UNKNOWN_TEXT_START}zebra-43"
private const val SECRET_MIDDLE = "pa\"ss\\word"
private const val CONTROL_SECRET_MIDDLE = "pa\tss\nword"

class RunVariablesTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var folder: Path

    private val harness by lazy { RunCommandHarness(home, folder) }

    @Test
    fun `hides the typed text in the step's place`() {
        writePortFile(home, NOTES)
        val script = harness.script("login.cdb", "type $SECRET --into Password")

        val result = harness.run(script)

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("$script:1  type (text hidden)\n", result.stderr)
        assertFalse(result.stdout.contains(SECRET), result.stdout)
    }

    @Test
    fun `runs steps with variables`() {
        writePortFile(home, NOTES)
        harness.environment = mapOf("OPTION" to "--contains")
        val script = harness.script("login.cdb", "tap \${BUTTON} \${OPTION}")

        val result = harness.run(script, "--var", "BUTTON=Save")

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("$script:1  tap Save --contains\n", result.stderr)
        assertEquals(1, harness.agent.sent.size)
    }

    @Test
    fun `never prints a secret in text mode`() {
        writePortFile(home, NOTES)
        harness.environment = mapOf("SHOWN" to SHOWN_SECRET, "UNKNOWN" to UNKNOWN_SECRET)
        val script = harness.script("login.cdb", "tap \${SHOWN}", "tap \${UNKNOWN}")

        val result = harness.run(script, "--secret", "SHOWN", "--secret", "UNKNOWN")

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertSecretsAbsent(result.stdout + result.stderr)
        assertTrue(result.stdout.contains("\${SHOWN}"), result.stdout)
        assertTrue(result.stderr.contains("\${UNKNOWN}"), result.stderr)
    }

    @Test
    fun `never puts a secret in the json report`() {
        writePortFile(home, NOTES)
        harness.environment = mapOf("SHOWN" to SHOWN_SECRET, "UNKNOWN" to UNKNOWN_SECRET)
        val script = harness.script("login.cdb", "tap \${SHOWN}", "tap \${UNKNOWN}")

        val result = harness.run(script, "--secret", "SHOWN", "--secret", "UNKNOWN", "--json")

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertSecretsAbsent(result.stdout + result.stderr)
        assertTrue(result.stdout.contains("\"step\":\"tap \${UNKNOWN}\""), result.stdout)
    }

    @Test
    fun `never prints a secret holding a quote or a backslash in text mode`() {
        val result = runSecretSteps(SECRET_MIDDLE)

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEscapedSecretsAbsent(result.stdout + result.stderr)
        assertTrue(result.stdout.contains("\${SHOWN}"), result.stdout)
        assertTrue(result.stderr.contains("\${UNKNOWN}"), result.stderr)
    }

    @Test
    fun `refuses a secret holding a tab or a line break before any step`() {
        val result = runSecretSteps(CONTROL_SECRET_MIDDLE)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("", result.stdout)
        assertTrue(result.stderr.startsWith("--secret SHOWN holds a tab"), result.stderr)
        assertEscapedSecretsAbsent(result.stderr)
        assertEquals(emptyList<SentCommand>(), harness.agent.sent)
    }

    @Test
    fun `never puts a secret holding a quote or a backslash in the json report`() {
        val result = runSecretSteps(SECRET_MIDDLE, "--json")

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEscapedSecretsAbsent(result.stdout + result.stderr)
        assertTrue(result.stdout.contains("\${SHOWN}"), result.stdout)
        assertTrue(result.stderr.contains("\${UNKNOWN}"), result.stderr)
    }

    private fun runSecretSteps(
        secretMiddle: String,
        vararg options: String,
    ): CliktCommandTestResult {
        writePortFile(home, NOTES)
        harness.environment =
            mapOf("SHOWN" to "$NAMED_AFTER_TEXT_START$secretMiddle", "UNKNOWN" to "$UNKNOWN_TEXT_START$secretMiddle")
        val script = harness.script("login.cdb", "tap \${SHOWN}", "tap \${UNKNOWN}")
        return harness.run(script, "--secret", "SHOWN", "--secret", "UNKNOWN", *options)
    }

    private fun assertEscapedSecretsAbsent(output: String) {
        assertFalse(output.contains("${NAMED_AFTER_TEXT_START}pa"), output)
        assertFalse(output.contains("${UNKNOWN_TEXT_START}pa"), output)
    }

    private fun assertSecretsAbsent(output: String) {
        assertFalse(output.contains(SHOWN_SECRET), output)
        assertFalse(output.contains(UNKNOWN_SECRET), output)
    }
}
