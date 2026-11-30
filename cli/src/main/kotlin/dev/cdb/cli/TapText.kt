package dev.cdb.cli

import dev.cdb.cli.gesture.TapTargetNames

internal object TapText {
    const val HELP = "Tap an element by its text, its test tag or window coordinates."
    const val EXAMPLE = "Example: cdb tap \"Settings\""
    val TEXT_HELP = GestureText.textHelp("tap")
    val TAG_OPTION_HELP = GestureText.tagHelp("tap")
    val AT_MEANING = GestureText.atMeaning("tap")

    fun needsOneTarget(names: TapTargetNames): String =
        "Give exactly one of ${names.selector.text}, ${names.selector.tag} or ${names.at}."

    fun indexNeedsAnElement(names: TapTargetNames): String =
        "${names.selector.index} picks among matching elements, so it does not go with ${names.at}."

    fun malformedPoint(text: String): String = "\"$text\" is not a point. Give it as x,y, for example 120,45."
}
