package dev.cdb.cli

import dev.cdb.cli.selector.SelectorNames

internal object ScrollText {
    const val HELP = "Scroll the window, or an element in it, by wheel steps, or until an element shows."
    const val EXAMPLE = "Example: cdb scroll --until \"Item 80\" --in-tag results"
    const val DIRECTION_HELP = "Which way to scroll: up, down, left or right. Default: down."
    const val IN_OPTION_HELP =
        "Text of the element to scroll inside: an exact match on its name, unless --in-contains is given. " +
            "The window by default."
    const val IN_TAG_OPTION_HELP = "Test tag of the element to scroll inside."
    const val IN_INDEX_OPTION_HELP = "Which match to scroll inside when several match, counting from 0."
    const val UNTIL_OPTION_HELP =
        "Scroll until the element with this text shows: an exact match on its name, unless --contains is given."
    const val UNTIL_TAG_OPTION_HELP = "Scroll until the element with this test tag shows."
    const val UNTIL_INDEX_OPTION_HELP = "Not taken with --until, which stops at the first match that shows."

    fun stepsHelp(
        fewestSteps: Int,
        mostSteps: Int,
        defaultSteps: Int,
    ): String = "How many wheel steps to scroll, from $fewestSteps to $mostSteps. Default: $defaultSteps."

    fun maxStepsHelp(
        fewestSteps: Int,
        mostSteps: Int,
        defaultSteps: Int,
    ): String = "Most wheel steps to take with --until, from $fewestSteps to $mostSteps. Default: $defaultSteps."

    fun timeoutHelp(defaultMillis: Long): String =
        "Give up --until after this long, ${DurationText.CLI_FORMAT}. Default: ${DurationText.of(defaultMillis)}."

    fun indexWithUntil(names: SelectorNames): String =
        "${names.index} does not go with ${names.text}: the n-th match changes with every step, " +
            "so scrolling stops at the first match that shows."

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
