package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.DurationText

internal object LogExpectationText {
    const val NO_FILTER = "anything"

    fun noLineMatches(subject: ExpectationSubject): String =
        "No line of the log of ${subject.appLabel} matches ${subject.filters}."

    fun linesMatch(
        lineCount: Int,
        subject: ExpectationSubject,
    ): String {
        if (lineCount == 1) return "1 line of the log of ${subject.appLabel} matches ${subject.filters}."
        return "$lineCount lines of the log of ${subject.appLabel} match ${subject.filters}."
    }

    fun noLineMatchedWithin(
        subject: ExpectationSubject,
        timeoutMs: Long,
    ): String =
        "No line of the log of ${subject.appLabel} matched ${subject.filters} " +
            "within ${DurationText.inLargestUnit(timeoutMs)}."

    fun exitedBeforeMatch(subject: ExpectationSubject): String =
        "${subject.appLabel} exited before a line matching ${subject.filters} was logged."

    fun lineMatches(subject: ExpectationSubject): String =
        "A line of the log of ${subject.appLabel} matches ${subject.filters}."
}
