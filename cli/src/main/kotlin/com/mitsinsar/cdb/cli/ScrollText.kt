package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.selector.SelectorNames
import com.mitsinsar.cdb.cli.selector.SelectorText

internal object ScrollText {
    const val HELP =
        "Scroll the window, an element in it, or what is under a point, by wheel steps, or until an element shows."
    const val EXAMPLE =
        "Example: cdb scroll --to \"Save\"\n\n" +
            "Example: cdb scroll up --at 400,300\n\n" +
            "Example: cdb scroll --until \"Item 80\" --in-tag results\n\n" +
            "Example: cdb scroll --until \"^Item 8[0-9]$\" --regex --in-role list"
    const val DIRECTION_HELP = "Which way to scroll: up, down, left or right. Default: down."
    const val IN_TAG_OPTION_HELP = "Test tag of the element to scroll inside."
    const val IN_INDEX_OPTION_HELP = "Which match to scroll inside when several match, counting from 0."
    const val IN_MARK_OPTION_HELP = "Number of the element to scroll inside, ${SelectorText.MARK_SOURCE}."
    const val UNTIL_TAG_OPTION_HELP = "Scroll until the element with this test tag shows."

    val AT_HELP = GestureText.atHelp("scroll at")

    fun inHelp(containsName: String): String =
        "Text of the element to scroll inside: an exact match on its name, unless $containsName is given. " +
            "The window by default."

    fun untilHelp(containsName: String): String =
        "Scroll until the element with this text shows: an exact match on its name, unless $containsName is given."

    fun stepsHelp(
        fewestSteps: Int,
        mostSteps: Int,
        defaultSteps: Int,
    ): String = "How many wheel steps to scroll, from $fewestSteps to $mostSteps. Default: $defaultSteps."

    fun maxStepsHelp(
        steps: IntRange,
        defaultSteps: Int,
        untilName: String,
    ): String =
        "Most wheel steps to take with $untilName, from ${steps.first} to ${steps.last}. Default: $defaultSteps."

    fun timeoutHelp(
        defaultMillis: Long,
        format: String,
        untilName: String,
    ): String = "Give up $untilName after this long, $format. Default: ${DurationText.of(defaultMillis)}."

    fun stepsWithUntil(
        stepsFlag: String,
        names: SelectorNames,
    ): String = "$stepsFlag does not go with ${names.text}; ${names.text} scrolls until the element shows."

    fun needsUntil(
        flag: String,
        names: SelectorNames,
    ): String = "$flag limits ${names.text}, so it needs ${names.text}."

    fun scrolled(
        directionName: String,
        stepsText: String,
    ): String = "Scrolled $directionName $stepsText"

    fun scrolledIn(
        scrolledText: String,
        containerText: String,
    ): String = "$scrolledText in $containerText"

    fun scrolledTo(
        nodeText: String,
        stepsText: String,
    ): String = "Scrolled to $nodeText in $stepsText"
}
