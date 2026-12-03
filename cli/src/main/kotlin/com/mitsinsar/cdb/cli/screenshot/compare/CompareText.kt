package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.text.numberText
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.math.BigDecimal
import java.math.MathContext
import java.nio.file.Path

private const val PERCENT = 100
private const val PERCENT_DIGITS = 2
private const val MAX_PERCENT_DIGITS = 17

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
    ): String {
        val ratio = differed.comparison.differentRatio
        val digits = digitsTellingApart(ratio, tolerance)
        return "${paths.screenshot} differs from ${paths.baseline}: ${pixelsDiffer(differed.comparison)} " +
            "(${percentText(ratio, digits)}), " +
            "more than the tolerance of ${percentText(tolerance, digits)}. Difference: ${differed.diffPath}"
    }

    fun sizeMismatch(
        paths: ComparedPaths,
        current: CommandResult.ScreenshotResult,
        mismatch: PixelComparison.SizeMismatch,
    ): String =
        "${paths.screenshot} is ${current.width}x${current.height} pixels and ${paths.baseline} is " +
            "${mismatch.baselineWidth}x${mismatch.baselineHeight}, so they cannot be compared. " +
            "This screenshot is at scale ${numberText(current.scale)}: " +
            "take the baseline with the same window size on a display of the same scale."

    fun percentText(
        ratio: Double,
        digits: Int = PERCENT_DIGITS,
    ): String {
        val percent = BigDecimal(ratio * PERCENT).round(MathContext(digits))
        return "${percent.stripTrailingZeros().toPlainString()}%"
    }

    private fun digitsTellingApart(
        ratio: Double,
        tolerance: Double,
    ): Int =
        (PERCENT_DIGITS..MAX_PERCENT_DIGITS).firstOrNull { digits ->
            percentText(ratio, digits) != percentText(tolerance, digits)
        } ?: MAX_PERCENT_DIGITS

    private fun pixelsDiffer(comparison: PixelComparison.Compared): String =
        "${comparison.differentPixels} of ${comparison.comparedPixels} pixels differ"
}
