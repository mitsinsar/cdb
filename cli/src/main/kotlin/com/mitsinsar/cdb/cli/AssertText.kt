package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.holdsPhrase
import com.mitsinsar.cdb.protocol.request.ElementCheck

internal object AssertText {
    const val VERB = "check"
    const val HELP = "Check that an element exists, is gone, or has a value or a state."
    const val EXAMPLE =
        "Example: cdb assert \"Locked\" --disabled\n\nExample: cdb assert \"Volume\" --value 50\n\n" +
            "Example: cdb assert --tag remember --checked"
    const val TAG_HELP = "Test tag of the element to check."
    val MARK_HELP = GestureText.markHelp(VERB)
    const val INDEX_OPTION_HELP = "Which match to check when several match, counting from 0."
    const val GONE_OPTION_HELP = "Pass when no element matches."
    const val VALUE_OPTION_HELP = "Pass when the element's value is exactly this text."
    const val VALUE_CONTAINS_OPTION_HELP = "Pass when the element's value contains this text."
    const val VALUE_REGEX_OPTION_HELP = "Pass when this pattern occurs anywhere in the element's value."
    const val ENABLED_OPTION_HELP = "Pass when the element is enabled."
    const val DISABLED_OPTION_HELP = "Pass when the element is disabled."
    const val FOCUSED_OPTION_HELP = "Pass when the element has focus."
    private const val TOGGLES_HELP = "Covers Compose check boxes, switches, tri-state boxes and radio buttons."
    const val CHECKED_OPTION_HELP = "Pass when the element is checked. $TOGGLES_HELP"
    const val UNCHECKED_OPTION_HELP = "Pass when the element is not checked. $TOGGLES_HELP"
    const val SELECTED_OPTION_HELP = "Pass when the element is selected."

    fun textHelp(containsName: String): String = GestureText.textHelp(VERB, containsName)

    fun asserted(
        subject: String,
        check: ElementCheck,
    ): String = "Asserted $subject ${holdsPhrase(check)}"
}
