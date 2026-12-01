package dev.cdb.cli.screenshot.compare

import dev.cdb.cli.text.numberText
import dev.cdb.protocol.response.CommandResult
import java.math.BigDecimal
import java.math.MathContext
import java.nio.file.Path

private const val PERCENT = 100
private const val PERCENT_DIGITS = 2

internal data class ComparedPaths(
    val screenshot: Path,
    val baseline: Path,
)

internal object CompareText {
    fun matched(
        paths: ComparedPaths,
        comparison: PixelComparison.Compared,
    ): String = "${paths.screenshot} matches ${paths.baseline}: ${pixelsDiffer(comparison)}."

    fun differed(
        paths: ComparedPaths,
        differed: CompareOutcome.Differed,
        tolerance: Double,
    ): String =
        "${paths.screenshot} differs from ${paths.baseline}: ${pixelsDiffer(differed.comparison)} " +
            "(${percentText(differed.comparison.differentRatio)}), " +
            "more than the tolerance of ${percentText(tolerance)}. Difference: ${differed.diffPath}"

    fun sizeMismatch(
        paths: ComparedPaths,
        current: CommandResult.ScreenshotResult,
        mismatch: PixelComparison.SizeMismatch,
    ): String =
        "${paths.screenshot} is ${current.width}x${current.height} pixels and ${paths.baseline} is " +
            "${mismatch.baselineWidth}x${mismatch.baselineHeight}, so they cannot be compared. " +
            "This screenshot is at scale ${numberText(current.scale)}: " +
            "take the baseline with the same window size on a display of the same scale."

    fun percentText(ratio: Double): String {
        val percent = BigDecimal(ratio * PERCENT).round(MathContext(PERCENT_DIGITS))
        return "${percent.stripTrailingZeros().toPlainString()}%"
    }

    private fun pixelsDiffer(comparison: PixelComparison.Compared): String =
        "${comparison.differentPixels} of ${comparison.comparedPixels} pixels differ"
}
