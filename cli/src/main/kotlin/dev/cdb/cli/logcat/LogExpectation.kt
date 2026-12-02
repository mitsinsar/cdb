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

internal data class ExpectationCheck(
    val expectation: LogExpectation,
    val subject: ExpectationSubject,
)

internal fun isDecided(
    expectation: LogExpectation,
    matchedLineCount: Int,
): Boolean = expectation != LogExpectation.NONE && matchedLineCount > 0
