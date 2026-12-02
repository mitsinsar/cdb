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

internal fun chooseScreenshotMode(flags: ScreenshotModeFlags): ScreenshotMode {
    val compare = chooseCompare(flags.compare)
    if (flags.allWindows.isAsked) return allWindowsMode(flags, compare)
    val element = flags.element ?: return windowMode(flags, compare)
    return elementMode(flags, compare, element)
}

private fun allWindowsMode(
    flags: ScreenshotModeFlags,
    compare: CompareChoice,
): ScreenshotMode {
    val problem =
        listOfNotNull(
            (compare as? CompareChoice.Invalid)?.problem,
            AllWindowsText.WITH_WINDOW.takeIf { flags.allWindows.isWindowGiven },
            AllWindowsText.WITH_ELEMENT.takeIf { flags.element != null },
            AllWindowsText.WITH_MARKS.takeIf { flags.isMarked },
            AllWindowsText.WITH_COMPARE.takeIf { compare is CompareChoice.Chosen },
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
    flags: ScreenshotModeFlags,
    compare: CompareChoice,
    element: TapDraftChoice,
): ScreenshotMode {
    if (compare is CompareChoice.Invalid) return ScreenshotMode.Invalid(compare.problem)
    if (flags.isMarked) return ScreenshotMode.Invalid(ElementShotText.WITH_MARKS)
    if (compare is CompareChoice.Chosen) return ScreenshotMode.Invalid(ElementShotText.WITH_COMPARE)
    return when (element) {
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
