package com.mitsinsar.cdb.cli

internal object ClearText {
    const val EMPTY_TEXT_WITHOUT_CLEAR = "${InputText.EMPTY_TEXT} To only clear a field, add --clear."
    const val CLEARED_FOCUSED = "Cleared the focused element"

    fun cleared(elementText: String): String = "Cleared $elementText"
}
