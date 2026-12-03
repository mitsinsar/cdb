package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.screenshot.ScreenshotFlagNames
import java.nio.file.Path

private const val CURRENT_EXAMPLE = "current.png"
private const val DIFF_EXAMPLE = "diff.png"

internal object CompareRefusalText {
    const val NOT_AN_IMAGE = "the file is not an image"

    fun badTolerance(text: String): String =
        "${ScreenshotFlagNames.TOLERANCE} needs a percentage from 0% to 100%, such as 0.5%, not \"$text\"."

    fun badMask(
        mask: String,
        text: String,
    ): String = "$mask needs x,y,width,height in window coordinates, such as 10,20,200,30, not \"$text\"."

    fun missingBaseline(
        baseline: Path,
        names: CompareOptionNames,
    ): String = "The baseline $baseline does not exist. Save one first with ${names.saveBaseline} $baseline."

    fun outputIsBaseline(
        baseline: Path,
        names: CompareOptionNames,
    ): String =
        "The screenshot would be written over the baseline $baseline, so it would always match. " +
            "Write it to another file with ${names.output}, such as ${names.example.of(names.output, CURRENT_EXAMPLE)}."

    fun diffIsBaseline(
        baseline: Path,
        names: CompareOptionNames,
    ): String =
        "The difference image would be written over the baseline $baseline. " +
            "Give another file with ${names.diff}, such as ${names.example.of(names.diff, DIFF_EXAMPLE)}."

    fun diffIsOutput(
        output: Path,
        names: CompareOptionNames,
    ): String =
        "The difference image would be written over the screenshot $output, so the screenshot would be lost. " +
            "Give another file with ${names.diff} or ${names.output}, " +
            "such as ${names.example.of(names.diff, DIFF_EXAMPLE)}."

    fun unreadableBaseline(
        baseline: Path,
        reason: String,
    ): String = "Could not read the baseline $baseline as a PNG image: $reason."

    fun staleDiff(
        path: Path,
        reason: String,
    ): String =
        "The screenshot matches, but the difference image of an earlier run at $path could not be removed: $reason"

    fun unwritableDiff(
        path: Path,
        reason: String,
    ): String = "Could not write the difference image to $path: $reason"
}
