package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.screenshot.ScreenshotModeNames
import com.mitsinsar.cdb.protocol.tree.Bounds
import java.nio.file.Path

internal data class CompareFlagValues(
    val baseline: Path?,
    val diff: Path?,
    val threshold: Int?,
    val tolerance: Double?,
    val masks: List<Bounds>,
    val maskTags: List<String>,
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

internal fun chooseCompare(
    flags: CompareFlagValues,
    names: ScreenshotModeNames,
): CompareChoice {
    val baseline = flags.baseline
    if (baseline == null) {
        val orphan = orphanFlagOf(flags, names.compareOptions) ?: return CompareChoice.NotAsked
        return CompareChoice.Invalid(CompareUsageText.needsCompare(orphan, names.compare))
    }
    val settings =
        CompareSettings(
            baseline = baseline,
            diff = flags.diff,
            threshold = flags.threshold ?: DEFAULT_COMPARE_THRESHOLD,
            tolerance = flags.tolerance ?: DEFAULT_COMPARE_TOLERANCE,
            masks = flags.masks,
            maskTags = flags.maskTags,
            names = names.compareOptions,
        )
    return CompareChoice.Chosen(settings)
}

private fun orphanFlagOf(
    flags: CompareFlagValues,
    names: CompareOptionNames,
): String? =
    listOfNotNull(
        names.diff.takeIf { flags.diff != null },
        names.threshold.takeIf { flags.threshold != null },
        names.tolerance.takeIf { flags.tolerance != null },
        names.mask.takeIf { flags.masks.isNotEmpty() },
        names.maskTag.takeIf { flags.maskTags.isNotEmpty() },
    ).firstOrNull()
