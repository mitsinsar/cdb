package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.input.InputTargetNames
import com.mitsinsar.cdb.cli.selector.SelectorText

internal object ScrollToText {
    const val DIRECTION_NAME = "a direction"
    const val TAG_OPTION_HELP = "Scroll to the element with this test tag."
    const val INDEX_OPTION_HELP = "Which match to scroll to when several match, counting from 0."
    const val MARK_OPTION_HELP = "Number of the element to scroll to, ${SelectorText.MARK_SOURCE}."

    fun help(containsName: String): String =
        "Scroll the element with this text into view: an exact match on its name, unless $containsName is given."

    fun helpWithModifiers(
        containsName: String,
        regexName: String,
        roleName: String,
    ): String = "${help(containsName)} $containsName, $regexName and $roleName apply to it."

    fun conflict(
        toName: String,
        flagName: String,
    ): String = "$toName scrolls to one element by itself, so it does not go with $flagName."

    fun conflictWithToForm(
        flagName: String,
        toName: String,
        toForm: String,
    ): String = "$flagName does not go with $toName; use $toForm."

    fun waitNeedsTarget(
        waitName: String,
        names: InputTargetNames,
        toName: String,
    ): String = "$waitName needs a target: add ${names.selector.text}, ${names.selector.tag}, ${names.mark} or $toName"
}
