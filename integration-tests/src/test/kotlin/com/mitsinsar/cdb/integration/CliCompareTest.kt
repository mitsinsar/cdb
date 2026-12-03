package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.math.max
import kotlin.math.min

private const val INCREMENT_BUTTON_NAME = "Increment"
private const val COUNT_AFTER_FIRST_TAP = "Count: 1"
private const val COUNT_AFTER_SECOND_TAP = "Count: 2"
private const val CHANGED_PIXEL = 0xFFFF0000.toInt()
private const val MASK_MARGIN = 2.0
private const val CHECK_FAILED_EXIT_CODE = 1

class CliCompareTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `matches a baseline of the same screen`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val run = CompareRun(cdbHome, outputFolder)

        val result =
            withSearchField(sample, cdbHome) {
                run.saveBaseline()
                run.compare()
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `differs after the screen changed and writes a difference image`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val run = CompareRun(cdbHome, outputFolder)

        val result =
            withSearchField(sample, cdbHome) {
                run.saveIdleBaseline()
                tapAndWait(cdbHome, INCREMENT_BUTTON_NAME, COUNT_AFTER_FIRST_TAP)
                run.compare()
            }

        assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
        val difference = ImageIO.read(run.difference.toFile())
        val pixels = difference.getRGB(0, 0, difference.width, difference.height, null, 0, difference.width)
        assertTrue(pixels.any { pixel -> pixel == CHANGED_PIXEL }, "The difference image has no red pixel")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `matches again with the change masked`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val run = CompareRun(cdbHome, outputFolder)

        val (unmasked, masked) =
            withSearchField(sample, cdbHome) { app ->
                tapAndWait(cdbHome, INCREMENT_BUTTON_NAME, COUNT_AFTER_FIRST_TAP)
                val before = awaitNamedNode(app, COUNT_AFTER_FIRST_TAP).bounds
                run.saveIdleBaseline()
                tapAndWait(cdbHome, INCREMENT_BUTTON_NAME, COUNT_AFTER_SECOND_TAP)
                val mask = maskText(unionOf(before, awaitNamedNode(app, COUNT_AFTER_SECOND_TAP).bounds))
                run.compareWhenIdle(emptyList()) to run.compareWhenIdle(listOf("--mask", mask))
            }

        assertEquals(CHECK_FAILED_EXIT_CODE, unmasked.statusCode, "Stderr: ${unmasked.stderr}")
        assertEquals(0, masked.statusCode, "Stderr: ${masked.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `matches again with the changed element's tag masked`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val run = CompareRun(cdbHome, outputFolder)

        val (unmasked, masked) =
            withSearchField(sample, cdbHome) {
                run.saveIdleBaseline()
                runSucceeding(cdbHome, listOf("tap", REMEMBER_TEXT))
                runSucceeding(cdbHome, listOf("wait", "--tag", REMEMBER_TAG, "--checked"))
                run.compareWhenIdle(emptyList()) to run.compareWhenIdle(listOf("--mask-tag", REMEMBER_TAG))
            }

        assertEquals(CHECK_FAILED_EXIT_CODE, unmasked.statusCode, "Stderr: ${unmasked.stderr}")
        assertEquals(0, masked.statusCode, "Stderr: ${masked.stderr}")
    }

    private fun tapAndWait(
        cdbHome: Path,
        text: String,
        expected: String,
    ) {
        runSucceeding(cdbHome, listOf("tap", text))
        runSucceeding(cdbHome, listOf("wait", expected))
    }

    private fun runSucceeding(
        cdbHome: Path,
        arguments: List<String>,
    ) {
        val result = runCli(cdbHome, arguments)
        check(result.statusCode == 0) { "cdb ${arguments.joinToString(" ")} failed: ${result.stderr}" }
    }

    private fun unionOf(
        first: Bounds,
        second: Bounds,
    ): Bounds {
        val left = min(first.x, second.x)
        val top = min(first.y, second.y)
        val right = max(first.x + first.width, second.x + second.width)
        val bottom = max(first.y + first.height, second.y + second.height)
        return Bounds(left, top, right - left, bottom - top)
    }

    private fun maskText(bounds: Bounds): String {
        val left = max(0.0, bounds.x - MASK_MARGIN)
        val top = max(0.0, bounds.y - MASK_MARGIN)
        val width = bounds.x + bounds.width + MASK_MARGIN - left
        val height = bounds.y + bounds.height + MASK_MARGIN - top
        return listOf(left, top, width, height).joinToString(",")
    }
}

private class CompareRun(
    private val cdbHome: Path,
    outputFolder: Path,
) {
    private val baseline = outputFolder.resolve("base.png")
    private val shot = outputFolder.resolve("shot.png")
    val difference: Path = outputFolder.resolve("shot-diff.png")

    fun saveBaseline() {
        runCli(cdbHome, listOf("screenshot", "-o", baseline.toString()))
    }

    fun saveIdleBaseline() {
        awaitIdle()
        saveBaseline()
    }

    fun compare(masks: List<String> = emptyList()): CliktCommandTestResult =
        runCli(cdbHome, listOf("screenshot", "-o", shot.toString(), "--compare", baseline.toString()) + masks)

    fun compareWhenIdle(masks: List<String>): CliktCommandTestResult {
        awaitIdle()
        return compare(masks)
    }

    private fun awaitIdle() {
        val waited = runCli(cdbHome, listOf("wait", "--idle"))
        check(waited.statusCode == 0) { "The sample never became idle: ${waited.stderr}" }
    }
}
