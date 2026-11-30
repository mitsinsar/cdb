package dev.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val MISSPELLED_TEXT = "Right-clik me"
private const val CHECK_FAILED_EXIT_CODE = 1
private const val LATER_ROW_TEXT = "Row 40"
private const val MISSING_ROW_TEXT = "Row 99"
private const val COUNTER_TIMEOUT_MS = 10_000L
private const val DROPPED_TIMEOUT_MS = 10_000L

class CliGestureTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `double-taps from the command line`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, DOUBLE_CLICKS_ZERO)
                runCli(cdbHome, listOf("double-tap", "--tag", DOUBLE_TARGET_TAG))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.startsWith("Double-tapped "), "Stdout: ${result.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `right-click prints json with --json`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, RIGHT_CLICK_TEXT)
                runCli(cdbHome, listOf("right-click", "--json", RIGHT_CLICK_TEXT))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.contains("\"rightClicked\""), "Stdout: ${result.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `hover exits 1 with closest matches when nothing matches`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, RIGHT_CLICK_TEXT)
                runCli(cdbHome, listOf("hover", MISSPELLED_TEXT))
            }

        assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode)
        assertEquals("", result.stdout)
        assertTrue(result.stderr.startsWith("No element \"$MISSPELLED_TEXT\" in "), "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains("\"$RIGHT_CLICK_TEXT\""), "Stderr: ${result.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `scrolls until a row shows from the command line`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, FIRST_ROW_TEXT)
                runCli(cdbHome, listOf("scroll", "--until", LATER_ROW_TEXT, "--in-tag", ROWS_TAG))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.startsWith("Scrolled to "), "Stdout: ${result.stdout}")
        assertTrue(result.stdout.contains("\"$LATER_ROW_TEXT\" in "), "Stdout: ${result.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `exits 1 at the end of the list`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, FIRST_ROW_TEXT)
                runCli(cdbHome, listOf("scroll", "--until", MISSING_ROW_TEXT, "--in-tag", ROWS_TAG))
            }

        assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
        assertEquals("", result.stdout)
        val start = "Scrolled to the end of the element with tag \"$ROWS_TAG\" in "
        assertTrue(result.stderr.startsWith(start), "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains("without finding text \"$MISSING_ROW_TEXT\""), "Stderr: ${result.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `drags the card onto the drop zone from the command line`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, hasDropped) =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, DROP_ZONE_TEXT)
                val dragged = runCli(cdbHome, listOf("drag", "--tag", CARD_TAG, "--to", DROP_ZONE_TEXT))
                dragged to hasNodeNamedWithin(app, DROPPED_TEXT, DROPPED_TIMEOUT_MS)
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.startsWith("Dragged "), "Stdout: ${result.stdout}")
        assertTrue(hasDropped, "No \"$DROPPED_TEXT\" within $DROPPED_TIMEOUT_MS ms of dragging the card")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `long-presses from the command line`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, hasCount) =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, LONG_PRESSES_ZERO)
                val longPressed = runCli(cdbHome, listOf("long-press", "--tag", LONG_TARGET_TAG))
                longPressed to hasNodeNamedWithin(app, LONG_PRESSES_ONE, COUNTER_TIMEOUT_MS)
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.startsWith("Long-pressed "), "Stdout: ${result.stdout}")
        assertTrue(hasCount, "No \"$LONG_PRESSES_ONE\" within $COUNTER_TIMEOUT_MS ms of long-pressing")
    }
}
