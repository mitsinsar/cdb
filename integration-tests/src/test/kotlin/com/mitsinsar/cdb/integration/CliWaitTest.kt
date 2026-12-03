package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val NO_APP_EXIT_CODE = 3
private const val LONG_WAIT = "60s"
private const val MID_WAIT_DROP = "the agent closed the connection"

class CliWaitTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `waits for a label that appears later through the cli`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withReadyApp(sample, cdbHome) {
                runCli(cdbHome, listOf("tap", "Show later"))
                runCli(cdbHome, listOf("wait", "Shown later"))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.startsWith("Found "), "Stdout: ${result.stdout}")
        assertTrue(result.stdout.contains("\"Shown later\" after "), "Stdout: ${result.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `exits three when the app quits mid-wait`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withReadyApp(sample, cdbHome) {
                runCli(cdbHome, listOf("tap", "Quit later"))
                runCli(cdbHome, listOf("wait", "Never shown", "--timeout", LONG_WAIT))
            }

        assertEquals(NO_APP_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stderr.startsWith("Could not reach "), "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains(": $MID_WAIT_DROP"), "Stderr: ${result.stderr}")
    }

    private fun withReadyApp(
        sample: SampleAppBuild,
        cdbHome: Path,
        use: () -> CliktCommandTestResult,
    ): CliktCommandTestResult =
        SampleAppProcess.start(sample, cdbHome).use { app ->
            app.awaitReady()
            val composed = runCli(cdbHome, listOf("wait", "Increment"))
            check(composed.statusCode == 0) { "The sample showed no \"Increment\": ${composed.stderr}" }
            use()
        }
}
