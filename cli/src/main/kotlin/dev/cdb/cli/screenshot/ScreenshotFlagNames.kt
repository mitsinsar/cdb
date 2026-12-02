package dev.cdb.cli.screenshot

import dev.cdb.cli.screenshot.compare.CompareOptionNames
import dev.cdb.cli.window.WINDOW_FLAG

internal object ScreenshotFlagNames {
    const val OUTPUT = "-o"
    const val MARKS = "--marks"
    const val COMPARE = "--compare"
    const val DIFF = "--diff"
    const val THRESHOLD = "--threshold"
    const val TOLERANCE = "--tolerance"
    const val MASK = "--mask"
    const val MASK_TAG = "--mask-tag"
    const val ALL_WINDOWS = "--all-windows"
}

internal val CLI_COMPARE_OPTION_NAMES =
    CompareOptionNames(
        diff = ScreenshotFlagNames.DIFF,
        threshold = ScreenshotFlagNames.THRESHOLD,
        tolerance = ScreenshotFlagNames.TOLERANCE,
        mask = ScreenshotFlagNames.MASK,
        maskTag = ScreenshotFlagNames.MASK_TAG,
    )

internal val CLI_SCREENSHOT_NAMES =
    ScreenshotModeNames(
        window = WINDOW_FLAG,
        marks = ScreenshotFlagNames.MARKS,
        compare = ScreenshotFlagNames.COMPARE,
        allWindows = ScreenshotFlagNames.ALL_WINDOWS,
        compareOptions = CLI_COMPARE_OPTION_NAMES,
    )
