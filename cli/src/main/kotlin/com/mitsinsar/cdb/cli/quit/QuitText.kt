package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.DurationText

internal object QuitText {
    const val HELP =
        "Ask an app to close its windows, as a user would, and wait for it to exit. " +
            "Never forces it: use cdb kill for that."
    const val EXAMPLE = "Example: cdb quit -a MyApp --timeout 20s"

    fun timeoutHelp(
        defaultMillis: Long,
        format: String,
    ): String = "How long to wait for the app to exit, $format. Default: ${DurationText.of(defaultMillis)}."

    fun quit(appLabel: String): String = "$appLabel quit."

    fun noWindow(
        appLabel: String,
        pid: Long,
    ): String =
        "$appLabel has no open window to close, so it cannot be asked to quit the way a user would. " +
            "Stop it with cdb kill -a $pid."

    fun stillRunning(
        appLabel: String,
        pid: Long,
        timeoutText: String,
    ): String =
        "$appLabel is still running $timeoutText after its windows were asked to close. " +
            "It may be asking something, such as whether to save: run cdb dump -a $pid to see. " +
            "cdb kill -a $pid stops it."

    fun keptRunning(appLabel: String): String =
        "All windows of $appLabel closed; the app keeps running (it may live in the menu bar). " +
            "Use cdb kill, or cdb quit --force."

    fun waiting(appLabel: String): String = "Waiting for $appLabel to exit…"
}
