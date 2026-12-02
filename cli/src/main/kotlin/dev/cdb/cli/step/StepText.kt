package dev.cdb.cli.step

internal object StepText {
    const val HIDDEN_TEXT = "(text hidden)"
    const val QUOTE_TEXT_HINT = "Quote text that holds spaces, as in a shell: type \"Ada Lovelace\" --into Name"

    fun hiddenText(command: String): String = "$command $HIDDEN_TEXT"

    fun unsplittable(
        problem: SplitProblem,
        column: Int,
    ): String =
        when (problem) {
            SplitProblem.UNCLOSED_DOUBLE_QUOTE, SplitProblem.UNCLOSED_SINGLE_QUOTE -> {
                "the quote opened at column $column is never closed"
            }

            SplitProblem.TRAILING_BACKSLASH -> {
                "the line ends with a \\ that escapes nothing. Write \\\\ for a backslash"
            }
        }
}
