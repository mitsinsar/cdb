package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.StepText

internal object ScriptRefusalText {
    const val NO_SUCH_FILE = "no such file"
    const val ACCESS_DENIED = "permission denied"
    const val NOT_UTF_8 = "it is not UTF-8 text"

    fun unreadable(
        fileName: String,
        reason: String,
    ): String = "Could not read the script $fileName: $reason."

    fun unsplittable(
        fileName: String,
        unsplittable: ScriptRead.Unsplittable,
    ): String {
        val split = unsplittable.split
        val place = RunText.place(fileName, unsplittable.line)
        if (StepText.isPlacedByColumn(split.problem)) return "$place:${split.column}: ${StepText.unsplittable(split)}."
        return "$place: ${StepText.unsplittable(split)}."
    }

    fun noSteps(fileName: String): String = "$fileName has no steps: every line is blank or a comment."

    fun notAStep(
        fileName: String,
        line: Int,
        commandName: String,
    ): String = "${RunText.place(fileName, line)}: $commandName cannot run as a step of a script."

    fun attaching(
        fileName: String,
        line: Int,
    ): String =
        "${RunText.place(fileName, line)}: launch --attach hands the terminal to the app, so it cannot run as a step " +
            "of a script. Use launch, then wait for what the script needs."

    fun unusable(
        fileName: String,
        line: Int,
        cliText: String,
    ): String = "${RunText.place(fileName, line)}: $cliText"

    fun checkBroke(
        fileName: String,
        line: Int,
        stackTrace: String,
    ): String = "${RunText.place(fileName, line)}: cdb hit an internal error while checking this step: $stackTrace"
}
