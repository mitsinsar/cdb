@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val CHECK_FAILED_EXIT_CODE = 1
private const val EXIT_TIMEOUT_MS = 10_000L

class CliWindowsTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the main window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = withSearchField(sample, cdbHome) { runCli(cdbHome, listOf("windows")) }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        val line = result.stdout.trim()
        assertTrue(line.startsWith("0  frame  \"$SAMPLE_WINDOW_TITLE\""), "Stdout: ${result.stdout}")
        assertTrue(line.contains(" 900x400  scale "), "Stdout: ${result.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists both windows when the dialog is open`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val lines = withSearchField(sample, cdbHome) { openDialog(cdbHome) }

        assertEquals(2, lines.size, "Windows: $lines")
        assertTrue(lines[1].startsWith("1  frame  \"$DIALOG_TITLE\""), "Windows: $lines")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `asks which window when several are showing`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withSearchField(sample, cdbHome) {
                openDialog(cdbHome)
                runCli(cdbHome, listOf("window", "move", "--", OFF_SCREEN_POSITION))
            }

        assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains("has 2 windows; name one with -w:"), "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains("0  frame  \"$SAMPLE_WINDOW_TITLE\""), "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains("1  frame  \"$DIALOG_TITLE\""), "Stderr: ${result.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `moves a window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, lines) =
            withSearchField(sample, cdbHome) {
                openDialog(cdbHome)
                runCli(cdbHome, listOf("window", "move", "-w", DIALOG_TITLE, "--", OFF_SCREEN_POSITION)) to
                    windowLinesOf(cdbHome)
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.startsWith("Moved window 1 \"$DIALOG_TITLE\" of "), "Stdout: ${result.stdout}")
        assertTrue(lines[1].contains("$OFF_SCREEN_POSITION 300x200"), "Windows: $lines")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `resizes a window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, lines) =
            withSearchField(sample, cdbHome) {
                openDialog(cdbHome)
                runCli(cdbHome, listOf("window", "resize", "400x250", "-w", DIALOG_TITLE)) to windowLinesOf(cdbHome)
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.endsWith("to 400x250.\n"), "Stdout: ${result.stdout}")
        assertTrue(lines[1].contains(" 400x250 "), "Windows: $lines")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `closes a window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, lines) =
            withSearchField(sample, cdbHome) {
                openDialog(cdbHome)
                runCli(cdbHome, listOf("window", "close", "-w", DIALOG_TITLE)) to windowLinesOf(cdbHome)
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.startsWith("Closed window 1 \"$DIALOG_TITLE\" of "), "Stdout: ${result.stdout}")
        assertEquals(1, lines.size, "Windows: $lines")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports the window closed when the app exits on its last window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, hasExited) =
            withSearchField(sample, cdbHome) { app ->
                val closed = runCli(cdbHome, listOf("window", "close", "--json"))
                closed to awaitCondition(EXIT_TIMEOUT_MS) { !isProcessAlive(app.portFile.pid) }
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        val json = parseObject(result.stdout.trim())
        assertEquals(JsonBoolean(true), json.fields["closed"], "Stdout: ${result.stdout}")
        assertTrue(hasExited, "The app is still running")
    }
}
