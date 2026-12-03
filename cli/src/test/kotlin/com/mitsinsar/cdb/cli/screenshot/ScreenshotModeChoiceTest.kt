package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.gesture.TapDraftChoice
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.screenshot.compare.CompareFlagValues
import com.mitsinsar.cdb.cli.screenshot.compare.CompareSettings
import com.mitsinsar.cdb.cli.screenshot.compare.CompareUsageText
import com.mitsinsar.cdb.cli.screenshot.compare.DEFAULT_COMPARE_THRESHOLD
import com.mitsinsar.cdb.cli.screenshot.compare.DEFAULT_COMPARE_TOLERANCE
import com.mitsinsar.cdb.cli.screenshot.element.ElementShotText
import com.mitsinsar.cdb.cli.screenshot.windows.AllWindowsText
import com.mitsinsar.cdb.protocol.request.TapTarget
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
        assertEquals(ScreenshotMode.Plain, modeOf(plainFlags))
    }

    @Test
    fun `chooses marked`() {
        assertEquals(ScreenshotMode.Marked, modeOf(plainFlags.copy(isMarked = true)))
    }

    @Test
    fun `chooses compared`() {
        val mode = modeOf(plainFlags.copy(compare = noCompare.copy(baseline = baseline)))

        val threshold = DEFAULT_COMPARE_THRESHOLD
        val settings =
            CompareSettings(
                baseline,
                null,
                threshold,
                DEFAULT_COMPARE_TOLERANCE,
                emptyList(),
                emptyList(),
                CLI_COMPARE_OPTION_NAMES,
            )
        assertEquals(ScreenshotMode.Compared(settings), mode)
    }

    @Test
    fun `refuses marks with compare`() {
        val flags = plainFlags.copy(isMarked = true, compare = noCompare.copy(baseline = baseline))

        val expected = CompareUsageText.marksWithCompare(ScreenshotFlagNames.MARKS)
        assertEquals(ScreenshotMode.Invalid(expected), modeOf(flags))
    }

    @Test
    fun `names the option that needs compare`() {
        val flags = plainFlags.copy(compare = noCompare.copy(threshold = 3))

        assertEquals(ScreenshotMode.Invalid("--threshold needs --compare."), modeOf(flags))
    }

    @Test
    fun `chooses one element`() {
        val mode = modeOf(plainFlags.copy(element = save))

        assertEquals(ScreenshotMode.OneElement(save.target), mode)
    }

    @Test
    fun `refuses an element with marks`() {
        val mode = modeOf(plainFlags.copy(isMarked = true, element = save))

        assertEquals(ScreenshotMode.Invalid(ElementShotText.withMarks(CLI_SCREENSHOT_NAMES)), mode)
    }

    @Test
    fun `refuses an element with compare`() {
        val mode = modeOf(plainFlags.copy(compare = noCompare.copy(baseline = baseline), element = save))

        assertEquals(ScreenshotMode.Invalid(ElementShotText.withCompare(CLI_SCREENSHOT_NAMES)), mode)
    }

    @Test
    fun `chooses every window`() {
        val mode = modeOf(plainFlags.copy(allWindows = AllWindowsFlags(isAsked = true)))

        assertEquals(ScreenshotMode.AllWindows, mode)
    }

    @Test
    fun `refuses all windows with a window`() {
        val mode =
            modeOf(plainFlags.copy(allWindows = AllWindowsFlags(isAsked = true, isWindowGiven = true)))

        assertEquals(ScreenshotMode.Invalid(AllWindowsText.withWindow(CLI_SCREENSHOT_NAMES)), mode)
    }

    private fun modeOf(flags: ScreenshotModeFlags): ScreenshotMode = chooseScreenshotMode(flags, CLI_SCREENSHOT_NAMES)
}
