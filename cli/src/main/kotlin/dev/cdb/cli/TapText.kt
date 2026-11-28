package dev.cdb.cli

internal object TapText {
    const val HELP = "Tap an element by its text, its test tag or window coordinates."
    const val EXAMPLE = "Example: cdb tap \"Settings\""
    const val TEXT_HELP = "Text of the element to tap: an exact match on its name, unless --contains is given."
    const val CONTAINS_OPTION_HELP = "Match the text anywhere in the element's name."
    const val TAG_OPTION_HELP = "Test tag of the element to tap."
    const val AT_OPTION_HELP = "Window coordinates to tap, as x,y."
    const val INDEX_OPTION_HELP = "Which match to tap when several match, counting from 0."
    const val NEEDS_ONE_TARGET = "Give exactly one of a text, --tag or --at."
    const val CONTAINS_NEEDS_TEXT = "--contains matches a text, so it needs one."
    const val INDEX_NEEDS_AN_ELEMENT = "--index picks among matching elements, so it does not go with --at."

    fun malformedPoint(text: String): String = "\"$text\" is not a point. Give it as x,y, for example 120,45."
}
