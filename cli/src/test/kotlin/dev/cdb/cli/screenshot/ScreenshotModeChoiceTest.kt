package dev.cdb.cli.screenshot

import dev.cdb.cli.screenshot.compare.CompareFlagValues
import dev.cdb.cli.screenshot.compare.CompareRefusalText
import dev.cdb.cli.screenshot.compare.CompareSettings
import dev.cdb.cli.screenshot.compare.DEFAULT_COMPARE_THRESHOLD
import dev.cdb.cli.screenshot.compare.DEFAULT_COMPARE_TOLERANCE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class ScreenshotModeChoiceTest {
    private val noCompare = CompareFlagValues(null, null, null, null, emptyList(), emptyList())
    private val baseline = Path.of("baseline.png")
    private val plainFlags = ScreenshotModeFlags(isMarked = false, compare = noCompare)

    @Test
    fun `chooses plain with no flag`() {
        assertEquals(ScreenshotMode.Plain, chooseScreenshotMode(plainFlags))
    }

    @Test
    fun `chooses marked`() {
        assertEquals(ScreenshotMode.Marked, chooseScreenshotMode(plainFlags.copy(isMarked = true)))
    }

    @Test
    fun `chooses compared`() {
        val mode = chooseScreenshotMode(plainFlags.copy(compare = noCompare.copy(baseline = baseline)))

        val threshold = DEFAULT_COMPARE_THRESHOLD
        val settings = CompareSettings(baseline, null, threshold, DEFAULT_COMPARE_TOLERANCE, emptyList(), emptyList())
        assertEquals(ScreenshotMode.Compared(settings), mode)
    }

    @Test
    fun `refuses marks with compare`() {
        val flags = ScreenshotModeFlags(isMarked = true, compare = noCompare.copy(baseline = baseline))

        assertEquals(ScreenshotMode.Invalid(CompareRefusalText.MARKS_WITH_COMPARE), chooseScreenshotMode(flags))
    }
}
