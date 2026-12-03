package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.protocol.request.WINDOW_CLOSE_MAX_TIMEOUT_MS

internal object WindowCloseText {
    const val CLOSE_HELP = "Ask a window to close, as its close button does, and wait until it is gone."
    const val CLOSE_EXAMPLE = "Example: cdb window close -w \"Save changes?\""
    const val ONLY_WINDOW = "the only window"

    fun timeoutHelp(defaultMillis: Long): String =
        "How long to wait for the window to go, ${DurationText.CLI_FORMAT}, " +
            "at most ${DurationText.inLargestUnit(WINDOW_CLOSE_MAX_TIMEOUT_MS)}. " +
            "Default: ${DurationText.inLargestUnit(defaultMillis)}."

    fun timeoutTooLong(millis: Long): String =
        "$WINDOW_CLOSE_TIMEOUT_FLAG needs a duration of at most " +
            "${DurationText.inLargestUnit(WINDOW_CLOSE_MAX_TIMEOUT_MS)}, not ${DurationText.inLargestUnit(millis)}."

    fun waiting(
        window: String,
        appLabel: String,
    ): String = "Waiting for $window of $appLabel to close…"

    fun closed(subject: String): String = "Closed $subject."

    fun closedAppExited(
        window: String,
        appLabel: String,
    ): String = "Closed $window of $appLabel; the app exited."
}
