package dev.cdb.cli.screenshot

import dev.cdb.cli.screenshot.compare.CompareChoice
import dev.cdb.cli.screenshot.compare.CompareFlagValues
import dev.cdb.cli.screenshot.compare.CompareRefusalText
import dev.cdb.cli.screenshot.compare.CompareSettings
import dev.cdb.cli.screenshot.compare.chooseCompare

internal data class ScreenshotModeFlags(
    val isMarked: Boolean,
    val compare: CompareFlagValues,
)

internal sealed interface ScreenshotMode {
    data object Plain : ScreenshotMode

    data object Marked : ScreenshotMode

    data class Compared(
        val settings: CompareSettings,
    ) : ScreenshotMode

    data class Invalid(
        val problem: String,
    ) : ScreenshotMode
}

internal fun chooseScreenshotMode(flags: ScreenshotModeFlags): ScreenshotMode =
    when (val compare = chooseCompare(flags.compare)) {
        is CompareChoice.Invalid -> ScreenshotMode.Invalid(compare.problem)
        is CompareChoice.Chosen -> comparedMode(flags, compare.settings)
        CompareChoice.NotAsked -> uncomparedMode(flags)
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
