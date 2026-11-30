package dev.cdb.cli

internal object DragText {
    const val HELP = "Drag from an element or window coordinates to another, with the mouse button held down."
    const val EXAMPLE =
        "Example: cdb drag \"Card A\" --to \"Done column\"\n\nExample: cdb drag \"Card A\" --to-role list --to-index 1"
    const val TO_TAG_OPTION_HELP = "Test tag of the element to drag to."
    const val TO_INDEX_OPTION_HELP = "Which match to drag to when several match, counting from 0."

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

    fun durationTooLong(longestMillis: Long): String = "--duration must be at most ${DurationText.of(longestMillis)}."

    fun dragged(
        fromText: String,
        toText: String,
    ): String = "Dragged $fromText to $toText"
}
