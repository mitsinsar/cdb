package dev.cdb.cli.screenshot

import dev.cdb.cli.gesture.TapDraftChoice
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.screenshot.compare.CompareChoice
import dev.cdb.cli.screenshot.compare.CompareFlagValues
import dev.cdb.cli.screenshot.compare.CompareRefusalText
import dev.cdb.cli.screenshot.compare.CompareSettings
import dev.cdb.cli.screenshot.compare.chooseCompare
import dev.cdb.cli.screenshot.element.ElementShotText
import dev.cdb.cli.screenshot.windows.AllWindowsText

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
    val compare = chooseCompare(flags.compare)
    if (flags.allWindows.isAsked) return allWindowsMode(flags, compare, names)
    val element = flags.element ?: return windowMode(flags, compare)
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

private fun windowMode(
    flags: ScreenshotModeFlags,
    compare: CompareChoice,
): ScreenshotMode =
    when (compare) {
        is CompareChoice.Invalid -> ScreenshotMode.Invalid(compare.problem)
        is CompareChoice.Chosen -> comparedMode(flags, compare.settings)
        CompareChoice.NotAsked -> uncomparedMode(flags)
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
    flags: ScreenshotModeFlags,
    settings: CompareSettings,
): ScreenshotMode {
    if (flags.isMarked) return ScreenshotMode.Invalid(CompareRefusalText.MARKS_WITH_COMPARE)
    return ScreenshotMode.Compared(settings)
}

private fun uncomparedMode(flags: ScreenshotModeFlags): ScreenshotMode {
    if (flags.isMarked) return ScreenshotMode.Marked
    return ScreenshotMode.Plain
}
