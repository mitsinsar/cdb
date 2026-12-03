package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.text.sentenceStart

internal object WindowFailureText {
    fun elsewhere(
        subject: String,
        position: String,
        askedPosition: String,
    ): String =
        "${sentenceStart(subject)} is at $position, not $askedPosition: " +
            "the system kept it there, for example to keep it on a screen."

    fun otherSize(
        subject: String,
        size: String,
        askedSize: String,
    ): String =
        "${sentenceStart(subject)} is $size, not $askedSize: the app or the system kept it at that size, " +
            "for example because of a minimum size."

    fun notMinimised(subject: String): String =
        "${sentenceStart(subject)} is not minimised: the system did not minimise it."

    fun notRestored(
        subject: String,
        state: String,
    ): String = "${sentenceStart(subject)} is still $state: the system did not restore it."

    fun notFocused(
        subject: String,
        appName: String,
    ): String {
        val subjectStart = sentenceStart(subject)
        return "$subjectStart did not get keyboard focus: the system did not let $appName bring it to the front. " +
            "Click the window once, then try again."
    }

    fun keptByModal(
        subject: String,
        dialogName: String,
        pid: Long,
    ): String =
        "${sentenceStart(subject)} did not get keyboard focus: $dialogName is a modal dialog, " +
            "and it keeps the focus until it is answered or closed. Run cdb windows -a $pid to see it."

    fun stillOpen(
        open: WindowCloseOutcome.StillOpen,
        subject: String,
    ): String {
        val waited = DurationText.inLargestUnit(open.timeoutMs)
        return "${sentenceStart(subject)} is still open $waited after it was asked to close. " +
            "It may be asking something, such as whether to save: " +
            "run cdb windows -a ${open.app.pid} to see what it shows."
    }
}
