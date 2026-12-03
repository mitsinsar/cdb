package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.cli.text.countText

internal object GestureText {
    const val DOUBLE_TAP_HELP = "Double-tap an element by its text, its test tag or window coordinates."
    const val DOUBLE_TAP_EXAMPLE =
        "Example: cdb double-tap \"Settings\"\n\nExample: cdb double-tap \"^Row [0-9]+$\" --regex --index 2"
    const val RIGHT_CLICK_HELP = "Right-click an element by its text, its test tag or window coordinates."
    const val RIGHT_CLICK_EXAMPLE =
        "Example: cdb right-click \"Settings\"\n\nExample: cdb right-click --role image --index 0"
    const val HOVER_HELP = "Move the pointer over an element by its text, its test tag or window coordinates."
    const val HOVER_EXAMPLE = "Example: cdb hover \"Settings\"\n\nExample: cdb hover \"Help\" --role \"push button\""
    const val LONG_PRESS_HELP = "Press and hold an element by its text, its test tag or window coordinates."
    const val LONG_PRESS_EXAMPLE =
        "Example: cdb long-press \"Photo\" --hold 2s\n\nExample: cdb long-press \"^Photo\" --regex --role image"

    fun textHelp(
        verb: String,
        containsName: String,
    ): String = "Text of the element to $verb: an exact match on its name, unless $containsName is given."

    fun tagHelp(verb: String): String = "Test tag of the element to $verb."

    fun markHelp(verb: String): String = "Number of the element to $verb, ${SelectorText.MARK_SOURCE}."

    fun atMeaning(verb: String): String = "Window coordinates to $verb"

    fun atHelp(verb: String): String = "${atMeaning(verb)}, as x,y."

    fun holdHelp(
        range: LongRange,
        defaultMillis: Long,
        format: String,
    ): String =
        "How long to hold, $format, within ${rangeText(range.first, range.last)}. " +
            "Default: ${DurationText.of(defaultMillis)}."

    fun holdOutOfRange(
        shortestMillis: Long,
        longestMillis: Long,
    ): String = "--hold must be within ${rangeText(shortestMillis, longestMillis)}."

    fun steps(count: Int): String = countText(count, "step", "steps")

    private fun rangeText(
        shortestMillis: Long,
        longestMillis: Long,
    ): String = "${DurationText.of(shortestMillis)}..${DurationText.of(longestMillis)}"
}
