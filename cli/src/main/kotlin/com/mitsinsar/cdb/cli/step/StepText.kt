package com.mitsinsar.cdb.cli.step

private val VARIABLE_PROBLEMS = setOf(SplitProblem.UNCLOSED_VARIABLE, SplitProblem.BAD_VARIABLE_NAME)

internal object StepText {
    const val HIDDEN_TEXT = "(text hidden)"
    const val VARIABLE_NAME_RULE = "use letters, digits and _ , not starting with a digit"
    const val QUOTE_TEXT_HINT = "Quote text that holds spaces, as in a shell: type \"Ada Lovelace\" --into Name"

    fun hiddenText(command: String): String = "$command $HIDDEN_TEXT"

    fun unsplittable(split: LineWords.Unsplittable): String =
        when (split.problem) {
            SplitProblem.UNCLOSED_DOUBLE_QUOTE, SplitProblem.UNCLOSED_SINGLE_QUOTE -> {
                "the quote opened at column ${split.column} is never closed"
            }

            SplitProblem.TRAILING_BACKSLASH -> {
                "the line ends with a \\ that escapes nothing. Write \\\\ for a backslash"
            }

            SplitProblem.UNCLOSED_VARIABLE -> {
                "${split.written} is not closed; write \\${split.written} for a literal ${split.written}"
            }

            SplitProblem.BAD_VARIABLE_NAME -> {
                "${split.written} is not a variable name: $VARIABLE_NAME_RULE"
            }
        }

    fun isPlacedByColumn(problem: SplitProblem): Boolean = problem in VARIABLE_PROBLEMS
}
