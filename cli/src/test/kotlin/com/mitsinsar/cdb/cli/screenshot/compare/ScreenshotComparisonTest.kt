package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.screenshot.CLI_COMPARE_OPTION_NAMES
import com.mitsinsar.cdb.cli.screenshot.PixelImage
import com.mitsinsar.cdb.cli.screenshot.imageOf
import com.mitsinsar.cdb.cli.screenshot.pixelImageOf
import com.mitsinsar.cdb.cli.screenshot.pngBytesOf
import com.mitsinsar.cdb.cli.screenshot.readPng
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val BLACK = 0xFF000000.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()

class ScreenshotComparisonTest {
    @TempDir
    lateinit var folder: Path

    private val black = PixelImage(2, 2, IntArray(4) { BLACK })

    @Test
    fun `matches its own baseline`() {
        val outcome = compare(black, baseline = black)

        assertTrue(outcome is CompareOutcome.Matched, "Outcome: $outcome")
    }

    @Test
    fun `writes a difference image when they differ`() {
        val current = PixelImage(2, 2, intArrayOf(WHITE, BLACK, BLACK, BLACK))

        val outcome = compare(current, baseline = black)

        val differed = outcome as CompareOutcome.Differed
        assertEquals(folder.resolve("shot-diff.png"), differed.diffPath)
        val diff = pixelImageOf(checkNotNull(readPng(Files.readAllBytes(differed.diffPath))))
        assertEquals(0xFFFF0000.toInt(), diff.argb[0])
    }

    @Test
    fun `writes no difference image when they match`() {
        compare(black, baseline = black)

        assertFalse(Files.exists(folder.resolve("shot-diff.png")))
    }

    @Test
    fun `removes the difference image of an earlier run when they match`() {
        Files.write(folder.resolve("shot-diff.png"), pngBytesOf(imageOf(black)))

        compare(black, baseline = black)

        assertFalse(Files.exists(folder.resolve("shot-diff.png")))
    }

    @Test
    fun `leaves a directory at the difference path alone when they match`() {
        Files.createDirectory(folder.resolve("shot-diff.png"))

        compare(black, baseline = black)

        assertTrue(Files.isDirectory(folder.resolve("shot-diff.png")))
    }

    @Test
    fun `reports a size mismatch without a difference image`() {
        val wide = PixelImage(4, 1, IntArray(4) { BLACK })

        val outcome = compare(black, baseline = wide)

        assertEquals(CompareOutcome.SizeMismatch(PixelComparison.SizeMismatch(4, 1)), outcome)
        assertFalse(Files.exists(folder.resolve("shot-diff.png")))
    }

    @Test
    fun `reports a missing baseline`() {
        val check = checkedBaseline(settingsFor(folder.resolve("none.png")), shotPath())

        val failure = (check as BaselineCheck.Refused).failure
        assertEquals(ExitCode.BAD_USAGE, failure.exitCode)
        assertTrue(
            failure.message.endsWith(
                "does not exist. Save one first with cdb screenshot -o ${folder.resolve("none.png")}.",
            ),
        )
    }

    @Test
    fun `reports a baseline that is not a png`() {
        val baseline = Files.writeString(folder.resolve("baseline.png"), "not an image")

        val check = checkedBaseline(settingsFor(baseline), shotPath())

        val failure = (check as BaselineCheck.Refused).failure
        assertEquals(ExitCode.BAD_USAGE, failure.exitCode)
        assertEquals("Could not read the baseline $baseline as a PNG image: the file is not an image.", failure.message)
    }

    private fun compare(
        current: PixelImage,
        baseline: PixelImage,
    ): CompareOutcome {
        val baselinePath = Files.write(folder.resolve("baseline.png"), pngBytesOf(imageOf(baseline)))
        val prepared = (checkedBaseline(settingsFor(baselinePath), shotPath()) as BaselineCheck.Ready).prepared
        return compareWithBaseline(CapturedImage(current, shotPath()), prepared, emptyList())
    }

    private fun shotPath(): Path = folder.resolve("shot.png")

    private fun settingsFor(baseline: Path): CompareSettings =
        CompareSettings(
            baseline,
            null,
            DEFAULT_COMPARE_THRESHOLD,
            DEFAULT_COMPARE_TOLERANCE,
            emptyList(),
            emptyList(),
            CLI_COMPARE_OPTION_NAMES,
        )
}
