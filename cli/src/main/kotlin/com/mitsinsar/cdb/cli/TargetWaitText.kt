package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.input.InputTargetNames

internal object TargetWaitText {
    fun help(defaultMillis: Long): String =
        "Wait up to this long for the element to appear (default ${DurationText.of(defaultMillis)}; 0 to fail at once)"

    fun parameterHelp(
        defaultMillis: Long,
        longestMillis: Long,
        format: String,
    ): String =
        "How long to wait for the element to appear, $format, at most ${DurationText.of(longestMillis)}. " +
            "Default: ${DurationText.of(defaultMillis)}; 0 fails at once."

    fun needsTargetHelp(
        text: String,
        tag: String,
        mark: String,
    ): String = "A value above 0 needs a target: $text, $tag or $mark."

    fun tooLong(
        waitName: String,
        longestMillis: Long,
    ): String = "$waitName must be at most ${DurationText.of(longestMillis)}."

    fun needsTarget(
        waitName: String,
        names: InputTargetNames,
    ): String = "$waitName needs a target: add ${names.selector.text}, ${names.selector.tag} or ${names.mark}"

    fun notWithUntil(
        waitName: String,
        untilName: String,
        timeoutName: String,
    ): String = "$waitName does not go with $untilName; $untilName waits up to $timeoutName for its element."

    fun appAfterWaiting(
        appLabel: String,
        waitedMillis: Long,
    ): String = "$appLabel ${afterWaiting(waitedMillis)}"

    fun noWindowShowing(
        appLabel: String,
        waitedMillis: Long,
    ): String = "No window of $appLabel is showing ${afterWaiting(waitedMillis)}."

    fun agentCannotWait(appLabel: String): String =
        "$appLabel's agent cannot wait for elements; ran without waiting. Update cdb in the app to wait."

    private fun afterWaiting(waitedMillis: Long): String = "after waiting ${DurationText.of(waitedMillis)}"
}
