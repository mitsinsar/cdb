package dev.cdb.cli.logcat

import dev.cdb.protocol.request.REGEX_MAX_READS_PER_LOOKUP

internal object LogcatText {
    const val HELP = "Print the app's output, logging records and uncaught exceptions."
    const val EXAMPLE = "Example: cdb logcat -a MyApp --level warn --follow"

    fun tooExpensive(pattern: String): String =
        "The pattern \"$pattern\" is too expensive: matching the log with it took more than " +
            "$REGEX_MAX_READS_PER_LOOKUP character reads. Simplify it, or anchor it with ^ and \$."

    fun launchLogUnreadable(
        logFile: String,
        appName: String,
        reason: String,
    ): String = "Could not read the launch log $logFile of $appName: $reason."
}
