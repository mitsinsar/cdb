package com.mitsinsar.cdb.cli

internal object AwaitedText {
    const val IDLE_SUBJECT = "the app"
    const val SENTENCE_END = "."

    fun containedText(quotedText: String): String = "an element containing $quotedText"

    fun tag(quotedTag: String): String = "an element tagged $quotedTag"

    fun point(pointText: String): String = "the element at $pointText"

    fun toDisappear(awaited: String): String = "$awaited to disappear"

    fun toHold(
        awaited: String,
        expectation: String,
    ): String = "$awaited $expectation"

    fun toChange(awaited: String): String = "$awaited to change"

    fun toGoIdle(subject: String): String = "$subject to go idle"

    fun inApp(appLabel: String): String = " in $appLabel"

    fun fromApp(appLabel: String): String = " from $appLabel"

    fun busyReason(reason: String): String = ": ${reason.replaceFirstChar(Char::lowercaseChar)}"
}
