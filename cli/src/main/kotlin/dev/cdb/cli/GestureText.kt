package dev.cdb.cli

internal object GestureText {
    const val TEXT_HELP_START = "Text of the element to "
    const val TEXT_HELP_END = ": an exact match on its name, unless --contains is given."
    const val TAG_HELP_START = "Test tag of the element to "
    const val AT_MEANING_START = "Window coordinates to "

    const val DOUBLE_TAP_HELP = "Double-tap an element by its text, its test tag or window coordinates."
    const val DOUBLE_TAP_EXAMPLE = "Example: cdb double-tap \"Settings\""
    const val RIGHT_CLICK_HELP = "Right-click an element by its text, its test tag or window coordinates."
    const val RIGHT_CLICK_EXAMPLE = "Example: cdb right-click \"Settings\""
    const val HOVER_HELP = "Move the pointer over an element by its text, its test tag or window coordinates."
    const val HOVER_EXAMPLE = "Example: cdb hover \"Settings\""

    fun textHelp(verb: String): String = "$TEXT_HELP_START$verb$TEXT_HELP_END"

    fun tagHelp(verb: String): String = "$TAG_HELP_START$verb."

    fun atHelp(verb: String): String = "$AT_MEANING_START$verb, as x,y."
}
