package com.mitsinsar.cdb.cli

internal object DragText {
    const val HELP =
        "Drag from an element or window coordinates to another, with the mouse button held down, " +
            "optionally through points on the way."
    const val EXAMPLE =
        "Example: cdb drag \"Card A\" --to \"Done column\"\n\n" +
            "Example: cdb drag \"Card A\" --to-role list --to-index 1\n\n" +
            "Example: cdb drag --tag card --via 300,80 --to-at 40,80"
    const val TO_TAG_OPTION_HELP = "Test tag of the element to drag to."
    const val TO_INDEX_OPTION_HELP = "Which match to drag to when several match, counting from 0."
    const val VIA_MEANING =
        "Window point the pointer passes through on its way to the end, in the coordinates dump prints"

    fun toHelp(containsName: String): String =
        "Text of the element to drag to: an exact match on its name, unless $containsName is given."

    fun stepsHelp(
        fewestSteps: Int,
        mostSteps: Int,
        defaultSteps: Int,
    ): String = "How many pointer moves the drag takes, from $fewestSteps to $mostSteps. Default: $defaultSteps."

    fun durationHelp(
        defaultMillis: Long,
        longestMillis: Long,
        format: String,
    ): String =
        "How long the drag takes, $format, at most ${DurationText.of(longestMillis)}. " +
            "Default: ${DurationText.of(defaultMillis)}."

    fun viaHelp(mostPoints: Int): String = "$VIA_MEANING, as x,y. Repeat it for a path of up to $mostPoints points."

    fun tooFewSteps(
        stepsName: String,
        steps: Int,
        segments: Int,
    ): String = "$stepsName $steps is fewer than the $segments segments of the path; give at least $segments."

    fun tooManyViaPoints(
        viaName: String,
        count: Int,
        mostPoints: Int,
    ): String = "$viaName gives $count points; a path takes at most $mostPoints."

    fun durationTooLong(longestMillis: Long): String = "--duration must be at most ${DurationText.of(longestMillis)}."

    fun dragged(
        fromText: String,
        toText: String,
    ): String = "Dragged $fromText to $toText"
}
