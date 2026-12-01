package dev.cdb.cli.window

import dev.cdb.cli.text.sentenceStart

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
}
