package dev.cdb.cli

import dev.cdb.cli.tap.TapTargetNames

internal object TapText {
    const val HELP = "Tap an element by its text, its test tag or window coordinates."
    const val EXAMPLE = "Example: cdb tap \"Settings\""
    const val TEXT_HELP = "Text of the element to tap: an exact match on its name, unless --contains is given."
    const val TAG_OPTION_HELP = "Test tag of the element to tap."
    const val AT_MEANING = "Window coordinates to tap"
    const val AT_OPTION_HELP = "$AT_MEANING, as x,y."

    fun needsOneTarget(names: TapTargetNames): String =
        "Give exactly one of ${names.selector.text}, ${names.selector.tag} or ${names.at}."

    fun indexNeedsAnElement(names: TapTargetNames): String =
        "${names.selector.index} picks among matching elements, so it does not go with ${names.at}."

    fun malformedPoint(text: String): String = "\"$text\" is not a point. Give it as x,y, for example 120,45."
}
