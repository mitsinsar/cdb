package dev.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val MISSPELLED_TEXT = "Right-clik me"
private const val CHECK_FAILED_EXIT_CODE = 1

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
}
