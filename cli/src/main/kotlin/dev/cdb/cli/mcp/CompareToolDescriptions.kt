package dev.cdb.cli.mcp

import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.screenshot.compare.DEFAULT_COMPARE_THRESHOLD
import dev.cdb.mcp.tools.cdb.ParameterName

internal fun compareParameters(): Map<String, String> =
    mapOf(
        ParameterName.OUTPUT to McpToolText.OUTPUT_HELP,
        ParameterName.COMPARE to McpCompareText.COMPARE_HELP,
        ParameterName.DIFF to ScreenshotText.DIFF_OPTION_HELP,
        ParameterName.THRESHOLD to ScreenshotText.thresholdHelp(DEFAULT_COMPARE_THRESHOLD),
        ParameterName.TOLERANCE to McpCompareText.TOLERANCE_HELP,
        ParameterName.MASKS to McpCompareText.MASKS_HELP,
        ParameterName.MASK_TAGS to McpCompareText.MASK_TAGS_HELP,
    )
