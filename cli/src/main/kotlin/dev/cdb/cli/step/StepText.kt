package dev.cdb.cli.step

internal object StepText {
    const val HIDDEN_TEXT = "(text hidden)"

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
