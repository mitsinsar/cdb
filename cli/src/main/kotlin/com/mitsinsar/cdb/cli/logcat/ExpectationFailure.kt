package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode

internal fun firstBatchFailure(
    check: ExpectationCheck,
    matchedLineCount: Int,
): CommandFailure? = failureIfMissed(check, matchedLineCount) { subject -> missedText(matchedLineCount, subject) }

internal fun followFailure(
    check: ExpectationCheck,
    end: FollowEnd,
): CommandFailure? =
    when (end) {
        is FollowEnd.Stopped -> {
            failureIfMissed(check, end.lineCount, LogExpectationText::lineMatches)
        }

        is FollowEnd.TimedOut -> {
            failureIfMissed(check, 0) { subject -> LogExpectationText.noLineMatchedWithin(subject, end.timeoutMs) }
        }

        is FollowEnd.AppExited -> {
            failureIfMissed(check, 0, LogExpectationText::exitedBeforeMatch)
        }

        is FollowEnd.Failed -> {
            end.failure
        }
    }

private fun missedText(
    matchedLineCount: Int,
    subject: ExpectationSubject,
): String {
    if (matchedLineCount == 0) return LogExpectationText.noLineMatches(subject)
    return LogExpectationText.linesMatch(matchedLineCount, subject)
}

private fun failureIfMissed(
    check: ExpectationCheck,
    matchedLineCount: Int,
    missedText: (ExpectationSubject) -> String,
): CommandFailure? {
    if (judge(check.expectation, matchedLineCount) is ExpectationVerdict.Met) return null
    return CommandFailure(ExitCode.CHECK_FAILED, missedText(check.subject))
}
