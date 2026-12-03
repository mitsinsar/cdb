package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val INCREMENT_BUTTON_NAME = "Increment"
private const val FIRST_ROWS_PATTERN = "^Row [1-3]$"
private const val FIRST_ROWS_COUNT = 3
private const val BAD_USAGE_EXIT_CODE = 2
private const val CHECK_FAILED_EXIT_CODE = 1

class CliCheckTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds the rows a regex matches and exits zero`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitRows(app, cdbHome)
                runCli(cdbHome, listOf("find", FIRST_ROWS_PATTERN, "--regex"))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        val lines = result.stdout.lines().filter { line -> line.isNotEmpty() }
        assertEquals(FIRST_ROWS_COUNT, lines.size, result.stdout)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `asserts a disabled button and exits zero`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitRows(app, cdbHome)
                runCli(cdbHome, listOf("assert", "Locked", "--disabled"))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.contains("is disabled"), "Stdout: ${result.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `exits one saying what was expected when a toggle is not checked`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitRows(app, cdbHome)
                runCli(cdbHome, listOf("assert", "--tag", "remember", "--checked"))
            }

        assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains("to be checked"), "Stderr: ${result.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds increment at its centre`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitRows(app, cdbHome)
                val centre = awaitNamedNode(app, INCREMENT_BUTTON_NAME).bounds.center
                runCli(cdbHome, listOf("find", "--at", "${centre.x},${centre.y}"))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        val firstLine = result.stdout.lines().first()
        assertTrue(firstLine.startsWith("window 0 push button \"$INCREMENT_BUTTON_NAME\""), result.stdout)
    }

    @Test
    fun `exits two when find is given a text and at`(
        @TempDir cdbHome: Path,
    ) {
        val result = runCli(cdbHome, listOf("find", "Row 1", "--at", "1,2"))

        assertEquals(BAD_USAGE_EXIT_CODE, result.statusCode)
    }

    private fun awaitRows(
        app: SampleAppProcess,
        cdbHome: Path,
    ) {
        app.awaitReady()
        val isShowing =
            awaitCondition(STARTUP_TIMEOUT_MS) { runCli(cdbHome, listOf("dump")).stdout.contains("\"Row 3\"") }
        check(isShowing) { "The sample window showed no \"Row 3\" within $STARTUP_TIMEOUT_MS ms" }
    }
}
