package dev.cdb.cli.screenshot.compare

import dev.cdb.cli.screenshot.ScreenshotFlagNames
import dev.cdb.protocol.tree.Bounds
import java.nio.file.Path

internal data class CompareFlagValues(
    val baseline: Path?,
    val diff: Path?,
    val threshold: Int?,
    val tolerance: Double?,
    val masks: List<Bounds>,
    val maskTags: List<String>,
    val isMarked: Boolean,
)

internal sealed interface CompareChoice {
    data object NotAsked : CompareChoice

    data class Chosen(
        val settings: CompareSettings,
    ) : CompareChoice

    data class Invalid(
        val problem: String,
    ) : CompareChoice
}

internal fun chooseCompare(flags: CompareFlagValues): CompareChoice {
    val baseline = flags.baseline
    if (baseline == null) return orphanFlagOf(flags)?.let(::needsCompare) ?: CompareChoice.NotAsked
    if (flags.isMarked) return CompareChoice.Invalid(CompareRefusalText.MARKS_WITH_COMPARE)
    val settings =
        CompareSettings(
            baseline = baseline,
            diff = flags.diff,
            threshold = flags.threshold ?: DEFAULT_COMPARE_THRESHOLD,
            tolerance = flags.tolerance ?: DEFAULT_COMPARE_TOLERANCE,
            masks = flags.masks,
            maskTags = flags.maskTags,
        )
    return CompareChoice.Chosen(settings)
}

private fun needsCompare(flag: String): CompareChoice = CompareChoice.Invalid(CompareRefusalText.needsCompare(flag))

private fun orphanFlagOf(flags: CompareFlagValues): String? =
    listOfNotNull(
        ScreenshotFlagNames.DIFF.takeIf { flags.diff != null },
        ScreenshotFlagNames.THRESHOLD.takeIf { flags.threshold != null },
        ScreenshotFlagNames.TOLERANCE.takeIf { flags.tolerance != null },
        ScreenshotFlagNames.MASK.takeIf { flags.masks.isNotEmpty() },
        ScreenshotFlagNames.MASK_TAG.takeIf { flags.maskTags.isNotEmpty() },
    ).firstOrNull()
