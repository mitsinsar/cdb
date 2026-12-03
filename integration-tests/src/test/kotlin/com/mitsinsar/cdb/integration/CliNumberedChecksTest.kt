package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val INCREMENT_BUTTON_NAME = "Increment"
private const val COUNT_BEFORE_TAP = "Count: 0"
private const val LINE_BELOW_THE_COLUMN = "Line 20"

class CliNumberedChecksTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds a numbered element`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val found =
            withSearchField(sample, cdbHome) {
                val shot = numberedScreenshot(cdbHome, outputFolder.resolve("shot.png"))
                runCli(cdbHome, listOf("find", "--mark", markNumberOf(shot, INCREMENT_BUTTON_NAME).toString()))
            }

        assertEquals(0, found.statusCode, "Stderr: ${found.stderr}")
        assertTrue(found.stdout.contains("push button \"$INCREMENT_BUTTON_NAME\""), "Stdout: ${found.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `asserts a numbered button is enabled`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val asserted =
            withSearchField(sample, cdbHome) {
                val shot = numberedScreenshot(cdbHome, outputFolder.resolve("shot.png"))
                val number = markNumberOf(shot, INCREMENT_BUTTON_NAME).toString()
                runCli(cdbHome, listOf("assert", "--mark", number, "--enabled"))
            }

        assertEquals(0, asserted.statusCode, "Stderr: ${asserted.stderr}")
        assertTrue(asserted.stdout.contains("is enabled"), "Stdout: ${asserted.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `waits for a numbered element`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val waited =
            withSearchField(sample, cdbHome) {
                val shot = numberedScreenshot(cdbHome, outputFolder.resolve("shot.png"))
                val number = markNumberOf(shot, COUNT_BEFORE_TAP).toString()
                runCli(cdbHome, listOf("tap", INCREMENT_BUTTON_NAME))
                runCli(cdbHome, listOf("wait", "--mark", number, "--gone"))
            }

        assertEquals(0, waited.statusCode, "Stderr: ${waited.stderr}")
        assertTrue(waited.stdout.startsWith("Gone after"), "Stdout: ${waited.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `scrolls inside a numbered list until a line shows`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val (scrolled, found) =
            withSearchField(sample, cdbHome) {
                val shot = numberedScreenshot(cdbHome, outputFolder.resolve("shot.png"))
                val number = markNumberTagged(shot, LINES_TAG).toString()
                runCli(cdbHome, listOf("scroll", "--until", LINE_BELOW_THE_COLUMN, "--in-mark", number)) to
                    runCli(cdbHome, listOf("find", LINE_BELOW_THE_COLUMN))
            }

        assertEquals(0, scrolled.statusCode, "Stderr: ${scrolled.stderr}")
        assertEquals(0, found.statusCode, "Stderr: ${found.stderr}")
    }
}
