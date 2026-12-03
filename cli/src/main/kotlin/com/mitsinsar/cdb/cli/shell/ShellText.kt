package com.mitsinsar.cdb.cli.shell

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.step.LineWords
import com.mitsinsar.cdb.cli.step.StepText
import com.mitsinsar.cdb.cli.text.alignedLines
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.cli.text.sentenceStart

private const val WORD_INDENT = "  "
private val OWN_WORD_ROWS =
    listOf(
        listOf("$HELP_WORD [<command>]", "Show the help of cdb or of one command."),
        listOf(HISTORY_WORD, "List the lines run so far, numbered from 1."),
        listOf("$RERUN_START<n>", "Run line n of the history again."),
        listOf(EXIT_WORD, "Leave the shell. End of input (Ctrl-D) leaves it too."),
    )

internal object ShellText {
    const val HELP = "Type cdb commands at a prompt, run against one app."
    const val EXAMPLE =
        "Example: cdb shell -a Demo\n\n" +
            StepText.QUOTE_TEXT_HINT
    const val NO_HISTORY_YET = "No line has run yet."
    const val UNUSABLE_LINE_LABEL = "unusable line (hidden)"
    val OWN_WORDS: String =
        (listOf("Shell words:") + alignedLines(OWN_WORD_ROWS).map { line -> WORD_INDENT + line }).joinToString("\n")

    fun start(app: String): String = "cdb shell for $app. Type $HELP_WORD for commands, $EXIT_WORD to leave."

    fun notRunningYet(app: String): String = "No app matches ${quoted(app)} yet; each line runs as cdb -a $app <line>."

    fun prompt(
        app: String,
        lastExitCode: Int,
    ): String {
        if (lastExitCode == ExitCode.DONE.value) return "cdb $app> "
        return "cdb $app (exit $lastExitCode)> "
    }

    fun noEntry(
        lineNumber: String,
        entryCount: Int,
    ): String = "No line $lineNumber in the history; it has $entryCount."

    fun notInShell(commandName: String): String = "$commandName cannot run inside the shell."

    fun unsplittable(split: LineWords.Unsplittable): String {
        val problem = StepText.unsplittable(split)
        if (StepText.isPlacedByColumn(split.problem)) return "Column ${split.column}: $problem."
        return sentenceStart(problem) + "."
    }

    fun checkBroke(stackTrace: String): String = "cdb hit an internal error while checking this line: $stackTrace"
}
