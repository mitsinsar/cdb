package dev.cdb.cli.mcp

import dev.cdb.cli.screenshot.compare.CHANNEL_MAX
import dev.cdb.cli.screenshot.compare.CompareFlagValues
import dev.cdb.cli.screenshot.compare.CompareRefusalText
import dev.cdb.cli.screenshot.compare.parseMask
import dev.cdb.cli.screenshot.compare.toleranceOfPercent
import dev.cdb.cli.text.quoted
import dev.cdb.mcp.tools.cdb.CompareArguments
import dev.cdb.mcp.tools.cdb.ParameterName
import dev.cdb.mcp.tools.cdb.ScreenshotRequest
import java.nio.file.Path

internal sealed interface CompareParameters {
    data class Read(
        val flags: CompareFlagValues,
    ) : CompareParameters

    data class Invalid(
        val problem: String,
    ) : CompareParameters
}

internal fun compareParametersOf(request: ScreenshotRequest): CompareParameters {
    val problem = compareProblemOf(request) ?: return CompareParameters.Read(flagValuesOf(request.compare))
    return CompareParameters.Invalid(problem)
}

private fun compareProblemOf(request: ScreenshotRequest): String? {
    val arguments = request.compare
    return listOfNotNull(
        arguments.threshold?.takeIf { threshold -> threshold > CHANNEL_MAX }?.let(McpCompareText::thresholdOutOfRange),
        McpCompareText.TOLERANCE_OUT_OF_RANGE.takeIf { isToleranceOutOfRange(arguments.tolerance) },
        arguments.masks.firstOrNull { mask -> parseMask(mask) == null }?.let(::badMask),
    ).firstOrNull()
}

private fun isToleranceOutOfRange(percent: Double?): Boolean = percent != null && toleranceOfPercent(percent) == null

private fun badMask(mask: String): String = CompareRefusalText.badMask(quoted(ParameterName.MASKS), mask)

private fun flagValuesOf(arguments: CompareArguments): CompareFlagValues =
    CompareFlagValues(
        baseline = arguments.compare?.let(Path::of),
        diff = arguments.diff?.let(Path::of),
        threshold = arguments.threshold,
        tolerance = arguments.tolerance?.let(::toleranceOfPercent),
        masks = arguments.masks.mapNotNull(::parseMask),
        maskTags = arguments.maskTags,
    )
