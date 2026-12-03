package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.numberText
import java.nio.file.Path

internal object ScreenshotText {
    const val SCREENSHOT_SUBJECT = "a screenshot of the app's window as a PNG."
    const val HELP = "Save $SCREENSHOT_SUBJECT Give a text, --tag, --role or --mark to save only one element."
    const val EXAMPLE = "Example: cdb screenshot -o shot.png\n\nExample: cdb screenshot --tag card -o card.png"
    const val ELEMENT_VERB = "capture"
    const val TAG_HELP = "Test tag of the element to capture alone."
    const val INDEX_HELP = "Which match to capture when several match, counting from 0."
    const val OUTPUT_OPTION_HELP = "File to write the PNG to. An existing file is overwritten."
    const val WINDOW_OPTION_HELP =
        "Window to capture, by title or by index. A number is an index. The first showing window by default."
    const val MARKS_OPTION_HELP =
        "Draw a numbered box around each element, print the list, and remember the numbers for --mark."
    const val COMPARE_OPTION_HELP = "Compare with this PNG; exit 1 when they differ."
    const val DIFF_OPTION_HELP =
        "Where to write the difference image when they differ. By default <output name>-diff.png next to the output."
    const val MASK_OPTION_HELP =
        "Leave this rectangle out of the comparison, as x,y,width,height in window coordinates. Repeatable."
    const val MASK_TAG_OPTION_HELP = "Leave every element with this test tag out of the comparison. Repeatable."
    const val DEFAULT_OUTPUT_FILE = "cdb-screenshot.png"
    const val SCREEN_CAPTURED =
        "Warning: the window could not draw itself to an image, so this is a capture of the screen. " +
            "It shows whatever covers the window, and on macOS needs Screen Recording permission."

    fun textHelp(containsName: String): String =
        "Text of the element to capture alone: an exact match on its name, unless $containsName is given."

    fun captured(
        width: Int,
        height: Int,
        scale: Double,
    ): String = "Captured ${width}x$height pixels at scale ${numberText(scale)}."

    fun thresholdHelp(default: Int): String =
        "A pixel differs when a colour channel differs by more than this, from 0 to 255. $default by default."

    fun toleranceHelp(default: String): String =
        "Share of compared pixels that may differ, as a percentage such as 0.5%. $default by default."

    fun missingFolder(folder: Path): String =
        "The folder $folder does not exist. Create it, or pick another path with -o."

    fun outputIsFolder(path: Path): String = "$path is a folder. Give a file path with -o, for example -o shot.png."

    fun unwritable(
        path: Path,
        reason: String,
    ): String = "Could not write the screenshot to $path: $reason"

    fun invalidImage(appLabel: String): String =
        "$appLabel sent a screenshot that is not valid base64. Check that cdb and the agent are the same version."

    fun notPng(appLabel: String): String =
        "$appLabel sent a screenshot that is not a PNG image. Check that cdb and the agent are the same version."

    fun missingTree(appLabel: String): String =
        "$appLabel sent a screenshot without its window's tree. Check that cdb and the agent are the same version."
}
