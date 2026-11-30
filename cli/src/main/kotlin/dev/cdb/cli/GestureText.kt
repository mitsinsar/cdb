package dev.cdb.cli

internal object GestureText {
    private const val TEXT_HELP_END = ": an exact match on its name, unless --contains is given."

    const val DOUBLE_TAP_HELP = "Double-tap an element by its text, its test tag or window coordinates."
    const val DOUBLE_TAP_EXAMPLE = "Example: cdb double-tap \"Settings\""
    const val RIGHT_CLICK_HELP = "Right-click an element by its text, its test tag or window coordinates."
    const val RIGHT_CLICK_EXAMPLE = "Example: cdb right-click \"Settings\""
    const val HOVER_HELP = "Move the pointer over an element by its text, its test tag or window coordinates."
    const val HOVER_EXAMPLE = "Example: cdb hover \"Settings\""
    const val LONG_PRESS_HELP = "Press and hold an element by its text, its test tag or window coordinates."
    const val LONG_PRESS_EXAMPLE = "Example: cdb long-press \"Photo\" --hold 2s"

    fun textHelp(verb: String): String = "Text of the element to $verb$TEXT_HELP_END"

    fun tagHelp(verb: String): String = "Test tag of the element to $verb."

    fun atMeaning(verb: String): String = "Window coordinates to $verb"

    fun atHelp(verb: String): String = "${atMeaning(verb)}, as x,y."

    fun holdHelp(
        defaultMillis: Long,
        shortestMillis: Long,
        longestMillis: Long,
    ): String =
        "How long to hold, ${DurationText.CLI_FORMAT}, within ${rangeText(shortestMillis, longestMillis)}. " +
            "Default: ${DurationText.of(defaultMillis)}."

    fun holdOutOfRange(
        shortestMillis: Long,
        longestMillis: Long,
    ): String = "--hold must be within ${rangeText(shortestMillis, longestMillis)}."

    fun steps(count: Int): String = if (count == 1) "1 step" else "$count steps"

    private fun rangeText(
        shortestMillis: Long,
        longestMillis: Long,
    ): String = "${DurationText.of(shortestMillis)}..${DurationText.of(longestMillis)}"
}
