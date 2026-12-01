package dev.cdb.cli.screenshot.compare

import dev.cdb.cli.screenshot.ScreenshotFlagNames
import java.nio.file.Path

internal object CompareRefusalText {
    const val MARKS_WITH_COMPARE =
        "${ScreenshotFlagNames.MARKS} draws boxes on the screenshot, so it cannot be compared with a baseline. " +
            "Leave out one of them."
    const val NOT_AN_IMAGE = "the file is not an image"

    fun needsCompare(flag: String): String = "$flag needs ${ScreenshotFlagNames.COMPARE}."

    fun badTolerance(text: String): String =
        "${ScreenshotFlagNames.TOLERANCE} needs a percentage from 0% to 100%, such as 0.5%, not \"$text\"."

    fun badMask(text: String): String =
        "${ScreenshotFlagNames.MASK} needs x,y,width,height in window coordinates, such as 10,20,200,30, not \"$text\"."

    fun missingBaseline(baseline: Path): String =
        "The baseline $baseline does not exist. Save one first with cdb screenshot -o $baseline."

    fun outputIsBaseline(baseline: Path): String =
        "The screenshot would be written over the baseline $baseline, so it would always match. " +
            "Write it to another file with ${ScreenshotFlagNames.OUTPUT}, " +
            "such as ${ScreenshotFlagNames.OUTPUT} current.png."

    fun diffIsBaseline(baseline: Path): String =
        "The difference image would be written over the baseline $baseline. " +
            "Give another file with ${ScreenshotFlagNames.DIFF}, such as ${ScreenshotFlagNames.DIFF} diff.png."

    fun diffIsOutput(output: Path): String =
        "The difference image would be written over the screenshot $output, so the screenshot would be lost. " +
            "Give another file with ${ScreenshotFlagNames.DIFF} or ${ScreenshotFlagNames.OUTPUT}, " +
            "such as ${ScreenshotFlagNames.DIFF} diff.png."

    fun unreadableBaseline(
        baseline: Path,
        reason: String,
    ): String = "Could not read the baseline $baseline as a PNG image: $reason."

    fun unknownMaskTag(
        windowIndex: Int,
        appName: String,
        tag: String,
    ): String =
        "No element in window $windowIndex of $appName has the test tag \"$tag\", so it cannot be masked. " +
            "Run cdb dump --compact to see the tags."

    fun unwritableDiff(
        path: Path,
        reason: String,
    ): String = "Could not write the difference image to $path: $reason"
}
