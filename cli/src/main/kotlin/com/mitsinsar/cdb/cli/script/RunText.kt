package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.ExitCodeText
import com.mitsinsar.cdb.cli.step.StepText
import com.mitsinsar.cdb.cli.text.countText

internal object RunText {
    const val HELP = "Run a file of cdb commands, one per line, and stop at the first that fails."
    const val EXAMPLE =
        "Example: cdb run login.cdb --var EMAIL=ada@example.com --secret PASSWORD\n\n" +
            StepText.QUOTE_TEXT_HINT
    const val FILE_HELP = "The script: one cdb command per line; blank lines and lines starting with # are skipped."

    fun stepPlace(
        fileName: String,
        step: ScriptStep,
    ): String = "${place(fileName, step.line)}  ${step.label}"

    fun ran(
        stepCount: Int,
        fileName: String,
        elapsed: String,
    ): String = "Ran ${countText(stepCount, "step", "steps")} from $fileName in $elapsed."

    fun stopped(
        fileName: String,
        result: RunResult,
    ): String {
        val failed = result.ran.last()
        val where = "${place(fileName, failed.step.line)}, step ${result.ran.size} of ${result.stepCount}"
        return "Stopped at $where: exit ${exitMeaning(result.exitCode)}."
    }

    fun place(
        fileName: String,
        line: Int,
    ): String = "$fileName:$line"

    private fun exitMeaning(exitCode: Int): String {
        val known = ExitCode.entries.firstOrNull { code -> code.value == exitCode } ?: return exitCode.toString()
        return "$exitCode, ${ExitCodeText.meaningOf(known)}"
    }
}
