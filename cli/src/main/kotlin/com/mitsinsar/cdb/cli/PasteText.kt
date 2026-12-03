package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.selector.SelectorText

internal object PasteText {
    const val HELP =
        "Paste text into the element that has keyboard focus, or into one you name, " +
            "through the clipboard. The clipboard is put back afterwards."
    const val EXAMPLE =
        "Example: cdb paste \"hello world\" --into \"Search\"\n\n" +
            "Example: cdb paste \"hello world\" --into \"^Search\" --regex --role text"
    const val TEXT_HELP = "Text to paste, as one argument. Put -- before a text that starts with -."
    const val INTO_TAG_OPTION_HELP = "Test tag of the element to tap before pasting."
    const val INTO_MARK_OPTION_HELP = "Number of the element to tap before pasting, ${SelectorText.MARK_SOURCE}."
    const val NO_RESTORE_OPTION_HELP = "Leave the pasted text on the clipboard instead of putting back what was there."
    const val EMPTY_TEXT = "The text to paste is empty."
    const val EXTRA_ARGUMENT = "Give the text to paste as one argument, in quotes."
    const val UNKNOWN_OPTION = "Unknown option. If the text to paste starts with -, put -- before it."

    fun intoHelp(containsName: String): String =
        "Text of the element to tap before pasting: an exact match on its name, unless $containsName is given."

    fun pasted(characterText: String): String = "Pasted $characterText"

    fun pastedInto(
        characterText: String,
        elementText: String,
    ): String = "${pasted(characterText)} into $elementText"
}
