package com.mitsinsar.cdb.cli

internal object TapText {
    const val HELP = "Tap an element by its text, its test tag or window coordinates."
    const val EXAMPLE = "Example: cdb tap \"Settings\"\n\nExample: cdb tap \"^Save\" --regex --role \"push button\""
    val TAG_OPTION_HELP = GestureText.tagHelp("tap")
    val AT_MEANING = GestureText.atMeaning("tap")

    fun malformedPoint(text: String): String = "\"$text\" is not a point. Give it as x,y, for example 120,45."
}
