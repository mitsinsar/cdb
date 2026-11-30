package dev.cdb.cli

internal object WaitText {
    const val HELP = "Wait until an element appears, disappears or changes, or until the app is idle."
    const val EXAMPLE = "Example: cdb wait \"Saved\" --timeout 30s\n\nExample: cdb wait \"^Saved\" --regex --role label"
    const val TEXT_HELP = "Text of the element to wait for: an exact match on its name, unless --contains is given."
    const val TAG_OPTION_HELP = "Test tag of the element to wait for."
    const val INDEX_OPTION_HELP =
        "Which match to wait for, or to watch with --changes, when several match, counting from 0. Not with --gone."
    const val GONE_OPTION_HELP = "Wait until no element matches."
    const val CHANGES_OPTION_HELP = "Wait until the matched element's name, value or states change."
    const val IDLE_OPTION_HELP = "Wait until the app has nothing left to recompose or animate."
    const val QUIET_OPTION_HELP = "Show no progress line, even in a terminal."
    private const val PROGRESS_ELLIPSIS = "…"

    fun timeoutHelp(
        defaultMillis: Long,
        format: String,
    ): String = "Give up after this long, $format. Default: ${DurationText.of(defaultMillis)}."

    fun pollHelp(
        defaultMillis: Long,
        format: String,
    ): String = "Shortest time between checks, $format. Default: ${DurationText.of(defaultMillis)}."

    fun quietForHelp(
        defaultMillis: Long,
        format: String,
    ): String =
        "How long the app must stay quiet before it counts as idle, $format. " +
            "Default: ${DurationText.of(defaultMillis)}."

    fun pollTooShort(shortestMillis: Long): String = "--poll must be at least ${DurationText.of(shortestMillis)}."

    fun found(
        nodeText: String,
        elapsedText: String,
    ): String = "Found $nodeText after $elapsedText"

    fun changed(
        nodeText: String,
        elapsedText: String,
    ): String = "Changed $nodeText after $elapsedText"

    fun gone(elapsedText: String): String = "Gone after $elapsedText"

    fun idle(elapsedText: String): String = "Idle after $elapsedText"

    fun progress(
        awaited: String,
        elapsedSeconds: Long,
    ): String = "waiting for $awaited$PROGRESS_ELLIPSIS ${elapsedSeconds}s"

    fun gaveUp(
        timeoutText: String,
        awaitedInApp: String,
    ): String = "Gave up after $timeoutText waiting for $awaitedInApp"
}
