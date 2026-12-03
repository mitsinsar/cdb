package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val PIPED_LINES = "tap Increment\nwait \"Count: 1\"\nhistory\nexit\n"
private const val FAILING_THEN_PASSING_LINES = "tap Incremnt\ntap Increment\n"
private const val TAPPED_START = "Tapped "
private val FIRST_HISTORY_LINE = Regex("""(?m)^\s+1\s+tap Increment$""")
private val SECOND_HISTORY_LINE = Regex("""(?m)^\s+2\s+wait "Count: 1"$""")

class CliShellTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `runs piped lines against the app`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val outcome = runShell(sample, cdbHome, PIPED_LINES)

        assertEquals(0, outcome.exitCode, "Stderr: ${outcome.stderr}")
        assertTrue(outcome.stdout.contains(TAPPED_START), "Stdout: ${outcome.stdout}")
        assertTrue(outcome.stdout.contains("label \"Count: 1\" after"), "Stdout: ${outcome.stdout}")
        assertTrue(FIRST_HISTORY_LINE.containsMatchIn(outcome.stdout), "Stdout: ${outcome.stdout}")
        assertTrue(SECOND_HISTORY_LINE.containsMatchIn(outcome.stdout), "Stdout: ${outcome.stdout}")
        assertTrue(outcome.stderr.contains("cdb shell for"), "Stderr: ${outcome.stderr}")
        assertFalse(outcome.stderr.contains("> "), "Stderr: ${outcome.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `keeps going after a failing line`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val outcome = runShell(sample, cdbHome, FAILING_THEN_PASSING_LINES)

        assertEquals(0, outcome.exitCode, "Stderr: ${outcome.stderr}")
        assertTrue(outcome.stderr.contains("No element \"Incremnt\""), "Stderr: ${outcome.stderr}")
        assertTrue(outcome.stdout.contains(TAPPED_START), "Stdout: ${outcome.stdout}")
    }

    private fun runShell(
        sample: SampleAppBuild,
        cdbHome: Path,
        input: String,
    ): ShellOutcome =
        SampleAppProcess.start(sample, cdbHome).use { app ->
            app.awaitReady()
            ShellProcess.start(cdbHome, app.portFile.pid.toString()).use { shell -> shell.finishWith(input) }
        }
}
