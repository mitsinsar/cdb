package com.mitsinsar.cdb.cli.shell

import com.mitsinsar.cdb.cli.step.LineWords
import com.mitsinsar.cdb.cli.step.splitWords

internal const val EXIT_WORD = "exit"
internal const val HELP_WORD = "help"
internal const val HISTORY_WORD = "history"
internal const val RERUN_START = '!'

internal sealed interface ShellInput {
    data object Exit : ShellInput
}

internal sealed interface ShellAction : ShellInput {
    data object Blank : ShellAction

    data class Help(
        val topic: List<String>,
    ) : ShellAction

    data object History : ShellAction

    data class Rerun(
        val lineNumber: String,
    ) : ShellAction

    data class Run(
        val words: List<String>,
    ) : ShellAction

    data class Unsplittable(
        val split: LineWords.Unsplittable,
    ) : ShellAction
}

internal fun classifyLine(line: String): ShellInput =
    when (val split = splitWords(line)) {
        is LineWords.Unsplittable -> ShellAction.Unsplittable(split)
        is LineWords.Split -> classifyWords(split.words)
    }

private fun classifyWords(words: List<String>): ShellInput {
    val first = words.firstOrNull() ?: return ShellAction.Blank
    if (first == HELP_WORD) return ShellAction.Help(words.drop(1))
    if (words.size > 1) return ShellAction.Run(words)
    return singleWordInput(first)
}

private fun singleWordInput(word: String): ShellInput {
    if (word == EXIT_WORD) return ShellInput.Exit
    if (word == HISTORY_WORD) return ShellAction.History
    val lineNumber = rerunLineNumberOf(word) ?: return ShellAction.Run(listOf(word))
    return ShellAction.Rerun(lineNumber)
}

private fun rerunLineNumberOf(word: String): String? {
    val digits = word.removePrefix(RERUN_START.toString())
    if (digits == word || digits.isEmpty() || !digits.all(Char::isDigit)) return null
    return digits
}
