package com.mitsinsar.cdb.cli

internal object ClipboardText {
    const val CLIPBOARD_HELP = "Read or write the app's clipboard."
    const val CLIPBOARD_EXAMPLE = "Example: cdb clipboard get"
    const val GET_HELP = "Print the text on the app's clipboard. Prints nothing when the clipboard holds no text."
    const val GET_EXAMPLE = "Example: cdb clipboard get"
    const val SET_HELP = "Put text on the app's clipboard."
    const val SET_EXAMPLE = "Example: cdb clipboard set \"hello world\""
    const val SET_TEXT_HELP = "Text to put on the clipboard, as one argument. Put -- before a text that starts with -."
    const val EMPTY_TEXT = "The text to put on the clipboard is empty."
    const val EXTRA_ARGUMENT = "Give the text to put on the clipboard as one argument, in quotes."
    const val UNKNOWN_OPTION = "Unknown option. If the text to put on the clipboard starts with -, put -- before it."

    fun set(characterCount: Int): String = "Set the clipboard (${InputText.characters(characterCount)})"
}
