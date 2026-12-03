package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.gesture.TapDraftChoice
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.screenshot.compare.CompareChoice
import com.mitsinsar.cdb.cli.screenshot.compare.CompareFlagValues
import com.mitsinsar.cdb.cli.screenshot.compare.CompareOptionNames
import com.mitsinsar.cdb.cli.screenshot.compare.CompareSettings
import com.mitsinsar.cdb.cli.screenshot.compare.CompareUsageText
import com.mitsinsar.cdb.cli.screenshot.compare.chooseCompare
import com.mitsinsar.cdb.cli.screenshot.element.ElementShotText
import com.mitsinsar.cdb.cli.screenshot.windows.AllWindowsText

internal data class AllWindowsFlags(
    val isAsked: Boolean = false,
    val isWindowGiven: Boolean = false,
)

internal data class ScreenshotModeFlags(
    val isMarked: Boolean,
    val compare: CompareFlagValues,
    val element: TapDraftChoice?,
    val allWindows: AllWindowsFlags,
)

internal data class ScreenshotModeNames(
    val window: String,
    val marks: String,
    val compare: String,
    val allWindows: String,
    val compareOptions: CompareOptionNames,
)

internal sealed interface ScreenshotMode {
    data object Plain : ScreenshotMode

    data object Marked : ScreenshotMode

    data class Compared(
        val settings: CompareSettings,
    ) : ScreenshotMode

    data class OneElement(
        val target: TargetDraft,
    ) : ScreenshotMode

    data object AllWindows : ScreenshotMode

    data class Invalid(
        val problem: String,
    ) : ScreenshotMode
}

internal fun chooseScreenshotMode(
    flags: ScreenshotModeFlags,
    names: ScreenshotModeNames,
): ScreenshotMode {
    val compare = chooseCompare(flags.compare, names)
    if (flags.allWindows.isAsked) return allWindowsMode(flags, compare, names)
    val element = flags.element ?: return windowMode(WindowModeFlags(flags, names), compare)
    return elementMode(ElementModeFlags(flags, element), compare, names)
}

private data class ElementModeFlags(
    val flags: ScreenshotModeFlags,
    val element: TapDraftChoice,
)

private fun allWindowsMode(
    flags: ScreenshotModeFlags,
    compare: CompareChoice,
    names: ScreenshotModeNames,
): ScreenshotMode {
    val problem =
        listOfNotNull(
            (compare as? CompareChoice.Invalid)?.problem,
            AllWindowsText.withWindow(names).takeIf { flags.allWindows.isWindowGiven },
            AllWindowsText.withElement(names).takeIf { flags.element != null },
            AllWindowsText.withMarks(names).takeIf { flags.isMarked },
            AllWindowsText.withCompare(names).takeIf { compare is CompareChoice.Chosen },
        ).firstOrNull() ?: return ScreenshotMode.AllWindows
    return ScreenshotMode.Invalid(problem)
}

private data class WindowModeFlags(
    val flags: ScreenshotModeFlags,
    val names: ScreenshotModeNames,
)

private fun windowMode(
    asked: WindowModeFlags,
    compare: CompareChoice,
): ScreenshotMode =
    when (compare) {
        is CompareChoice.Invalid -> ScreenshotMode.Invalid(compare.problem)
        is CompareChoice.Chosen -> comparedMode(asked, compare.settings)
        CompareChoice.NotAsked -> uncomparedMode(asked.flags)
    }

private fun elementMode(
    asked: ElementModeFlags,
    compare: CompareChoice,
    names: ScreenshotModeNames,
): ScreenshotMode {
    if (compare is CompareChoice.Invalid) return ScreenshotMode.Invalid(compare.problem)
    if (asked.flags.isMarked) return ScreenshotMode.Invalid(ElementShotText.withMarks(names))
    if (compare is CompareChoice.Chosen) return ScreenshotMode.Invalid(ElementShotText.withCompare(names))
    return when (val element = asked.element) {
        is TapDraftChoice.Chosen -> ScreenshotMode.OneElement(element.target)
        is TapDraftChoice.Invalid -> ScreenshotMode.Invalid(element.problem)
    }
}

private fun comparedMode(
    asked: WindowModeFlags,
    settings: CompareSettings,
): ScreenshotMode {
    if (asked.flags.isMarked) return ScreenshotMode.Invalid(CompareUsageText.marksWithCompare(asked.names.marks))
    return ScreenshotMode.Compared(settings)
}

private fun uncomparedMode(flags: ScreenshotModeFlags): ScreenshotMode {
    if (flags.isMarked) return ScreenshotMode.Marked
    return ScreenshotMode.Plain
}
