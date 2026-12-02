package dev.cdb.cli.logcat

internal enum class LogExpectation { NONE, SOME_LINE, NO_LINE }

internal sealed interface ExpectationVerdict {
    data object Met : ExpectationVerdict

    data class Missed(
        val matchedLineCount: Int,
    ) : ExpectationVerdict
}

internal data class ExpectationSubject(
    val appLabel: String,
    val filters: String,
)

internal fun judge(
    expectation: LogExpectation,
    matchedLineCount: Int,
): ExpectationVerdict {
    val isMet =
        when (expectation) {
            LogExpectation.NONE -> true
            LogExpectation.SOME_LINE -> matchedLineCount > 0
            LogExpectation.NO_LINE -> matchedLineCount == 0
        }
    if (isMet) return ExpectationVerdict.Met
    return ExpectationVerdict.Missed(matchedLineCount)
}

internal fun missedText(
    missed: ExpectationVerdict.Missed,
    subject: ExpectationSubject,
): String {
    if (missed.matchedLineCount == 0) return LogcatText.noLineMatches(subject.appLabel, subject.filters)
    return LogcatText.linesMatch(missed.matchedLineCount, subject.appLabel, subject.filters)
}
