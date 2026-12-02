package dev.cdb.cli.logcat

import dev.cdb.protocol.request.REGEX_MAX_READS_PER_LOOKUP

internal object LogcatText {
    const val HELP = "Print the app's output, logging records and uncaught exceptions."
    const val EXAMPLE = "Example: cdb logcat -a MyApp --level warn --follow"
    const val APP_HELP =
        "App by name or pid; a launch id also matches a launch record. Not needed when only one app is running."
    const val LEVEL_HELP = "Lowest level shown: trace, debug, info, warn or error. Default: trace (everything)."
    const val GREP_HELP = "Only lines containing this text (case-sensitive)."
    val REGEX_HELP =
        "Read ${LOGCAT_FLAGS.grep} as a regular expression that may match anywhere in a line. Anchor it with ^ and \$."
    const val UNCAUGHT_HELP = "Only uncaught exceptions."
    val TAIL_HELP =
        "Start with only the last <n> matching lines; 0 with ${LOGCAT_FLAGS.follow} shows only new ones."
    const val FOLLOW_HELP = "Keep printing new lines until interrupted, until the timeout, or until the app exits."
    val REGEX_NEEDS_GREP =
        "${LOGCAT_FLAGS.regex} reads the text of ${LOGCAT_FLAGS.grep} as a pattern, so it needs ${LOGCAT_FLAGS.grep}."
    const val NO_FILTER = "anything"
    val EXPECT_HELP =
        "Exit 1 unless a line passes the filters. With ${LOGCAT_FLAGS.follow}, stop at the first line that does."
    val EXPECT_NONE_HELP =
        "Exit 1 when a line passes the filters. With ${LOGCAT_FLAGS.follow}, stop at the first line that does."
    val EXPECTATIONS_CONFLICT = "${LOGCAT_FLAGS.expect} and ${LOGCAT_FLAGS.expectNone} ask opposite things; pass one."
    val TIMEOUT_NEEDS_FOLLOW =
        "${LOGCAT_FLAGS.timeout} limits ${LOGCAT_FLAGS.follow}, so it needs ${LOGCAT_FLAGS.follow}."

    fun timeoutHelp(format: String): String =
        "Stop following after this long, $format. Needs ${LOGCAT_FLAGS.follow}. Default: until interrupted."

    fun invalidPattern(problem: String): String = "${LOGCAT_FLAGS.regex} needs a valid pattern, but the $problem."

    fun negativeTail(tail: Int): String = "${LOGCAT_FLAGS.tail} needs 0 or more lines, not $tail."

    fun tooExpensive(pattern: String): String =
        "The pattern \"$pattern\" is too expensive: matching the log with it took more than " +
            "$REGEX_MAX_READS_PER_LOOKUP character reads. Simplify it, or anchor it with ^ and \$."

    fun noLineMatches(
        appLabel: String,
        filters: String,
    ): String = "No line of the log of $appLabel matches $filters."

    fun linesMatch(
        lineCount: Int,
        appLabel: String,
        filters: String,
    ): String {
        if (lineCount == 1) return "1 line of the log of $appLabel matches $filters."
        return "$lineCount lines of the log of $appLabel match $filters."
    }

    fun noLaunchLog(
        appName: String,
        launchId: String,
    ): String =
        "$appName ($launchId) was launched with --attach and no --log, so its output went to the terminal it ran in " +
            "and there is no launch log to read."

    fun launchLogUnreadable(
        logFile: String,
        appName: String,
        reason: String,
    ): String = "Could not read the launch log $logFile of $appName: $reason."
}
