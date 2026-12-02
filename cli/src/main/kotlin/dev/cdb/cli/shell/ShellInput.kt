package dev.cdb.cli.shell

import dev.cdb.cli.step.LineWords
import dev.cdb.cli.step.SplitProblem
import dev.cdb.cli.step.splitWords

internal const val EXIT_WORD = "exit"
internal const val HELP_WORD = "help"
internal const val HISTORY_WORD = "history"
internal const val RERUN_START = '!'

internal sealed interface ShellInput {
    data object Blank : ShellInput

    data object Exit : ShellInput

    data class Help(
        val topic: List<String>,
    ) : ShellInput

    data object History : ShellInput

    data class Rerun(
        val number: Int,
    ) : ShellInput

    data class Run(
        val words: List<String>,
    ) : ShellInput

    data class Unsplittable(
        val column: Int,
        val problem: SplitProblem,
    ) : ShellInput
}

internal fun classifyLine(line: String): ShellInput =
    when (val split = splitWords(line)) {
        is LineWords.Unsplittable -> ShellInput.Unsplittable(split.column, split.problem)
        is LineWords.Split -> classifyWords(split.words)
    }

private fun classifyWords(words: List<String>): ShellInput {
    val first = words.firstOrNull() ?: return ShellInput.Blank
    if (first == HELP_WORD) return ShellInput.Help(words.drop(1))
    if (words.size > 1) return ShellInput.Run(words)
    return singleWordInput(first)
}

private fun singleWordInput(word: String): ShellInput {
    if (word == EXIT_WORD) return ShellInput.Exit
    if (word == HISTORY_WORD) return ShellInput.History
    val number = rerunNumberOf(word) ?: return ShellInput.Run(listOf(word))
    return ShellInput.Rerun(number)
}

private fun rerunNumberOf(word: String): Int? {
    val digits = word.removePrefix(RERUN_START.toString())
    if (digits == word || digits.isEmpty() || !digits.all(Char::isDigit)) return null
    return digits.toIntOrNull()
}
