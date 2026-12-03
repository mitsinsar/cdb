package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val INCREMENT_BUTTON_NAME = "Increment"
private const val MISSPELLED_BUTTON_NAME = "Incremnt"
private const val CHECK_FAILED_EXIT_CODE = 1
private const val BAD_USAGE_EXIT_CODE = 2

class CliTapTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps by text and exits zero`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitIncrementButton(app, cdbHome)
                runCli(cdbHome, listOf("tap", INCREMENT_BUTTON_NAME))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.startsWith("Tapped "), "Stdout: ${result.stdout}")
        assertTrue(result.stdout.contains("\"$INCREMENT_BUTTON_NAME\" at "), "Stdout: ${result.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `exits one when nothing matches`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitIncrementButton(app, cdbHome)
                runCli(cdbHome, listOf("tap", MISSPELLED_BUTTON_NAME))
            }

        assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode)
        assertEquals("", result.stdout)
        assertTrue(result.stderr.startsWith("No element \"$MISSPELLED_BUTTON_NAME\" in "), "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains("\"$INCREMENT_BUTTON_NAME\""), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when both text and at are given`(
        @TempDir cdbHome: Path,
    ) {
        val result = runCli(cdbHome, listOf("tap", INCREMENT_BUTTON_NAME, "--at", "10,10"))

        assertEquals(BAD_USAGE_EXIT_CODE, result.statusCode)
        assertEquals("", result.stdout)
        assertTrue(result.stderr.contains("exactly one of"), "Stderr: ${result.stderr}")
    }

    private fun awaitIncrementButton(
        app: SampleAppProcess,
        cdbHome: Path,
    ) {
        app.awaitReady()
        val isShowing =
            awaitCondition(STARTUP_TIMEOUT_MS) {
                runCli(cdbHome, listOf("dump")).stdout.contains("\"$INCREMENT_BUTTON_NAME\"")
            }
        check(isShowing) { "The sample window showed no \"$INCREMENT_BUTTON_NAME\" within $STARTUP_TIMEOUT_MS ms" }
    }
}
