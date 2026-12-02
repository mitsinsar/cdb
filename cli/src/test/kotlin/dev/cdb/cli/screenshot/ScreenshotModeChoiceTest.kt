package dev.cdb.cli.screenshot

import dev.cdb.cli.gesture.TapDraftChoice
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.screenshot.compare.CompareFlagValues
import dev.cdb.cli.screenshot.compare.CompareRefusalText
import dev.cdb.cli.screenshot.compare.CompareSettings
import dev.cdb.cli.screenshot.compare.DEFAULT_COMPARE_THRESHOLD
import dev.cdb.cli.screenshot.compare.DEFAULT_COMPARE_TOLERANCE
import dev.cdb.cli.screenshot.element.ElementShotText
import dev.cdb.cli.screenshot.windows.AllWindowsText
import dev.cdb.protocol.request.TapTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class ScreenshotModeChoiceTest {
    private val noCompare = CompareFlagValues(null, null, null, null, emptyList(), emptyList())
    private val baseline = Path.of("baseline.png")
    private val plainFlags =
        ScreenshotModeFlags(isMarked = false, compare = noCompare, element = null, allWindows = AllWindowsFlags())
    private val save = TapDraftChoice.Chosen(TargetDraft.Given(TapTarget.ByTag("save", index = null)))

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
        val flags = plainFlags.copy(isMarked = true, compare = noCompare.copy(baseline = baseline))

        assertEquals(ScreenshotMode.Invalid(CompareRefusalText.MARKS_WITH_COMPARE), chooseScreenshotMode(flags))
    }

    @Test
    fun `chooses one element`() {
        val mode = chooseScreenshotMode(plainFlags.copy(element = save))

        assertEquals(ScreenshotMode.OneElement(save.target), mode)
    }

    @Test
    fun `refuses an element with marks`() {
        val mode = chooseScreenshotMode(plainFlags.copy(isMarked = true, element = save))

        assertEquals(ScreenshotMode.Invalid(ElementShotText.WITH_MARKS), mode)
    }

    @Test
    fun `refuses an element with compare`() {
        val mode = chooseScreenshotMode(plainFlags.copy(compare = noCompare.copy(baseline = baseline), element = save))

        assertEquals(ScreenshotMode.Invalid(ElementShotText.WITH_COMPARE), mode)
    }

    @Test
    fun `chooses every window`() {
        val mode = chooseScreenshotMode(plainFlags.copy(allWindows = AllWindowsFlags(isAsked = true)))

        assertEquals(ScreenshotMode.AllWindows, mode)
    }

    @Test
    fun `refuses all windows with a window`() {
        val mode =
            chooseScreenshotMode(plainFlags.copy(allWindows = AllWindowsFlags(isAsked = true, isWindowGiven = true)))

        assertEquals(ScreenshotMode.Invalid(AllWindowsText.WITH_WINDOW), mode)
    }
}
