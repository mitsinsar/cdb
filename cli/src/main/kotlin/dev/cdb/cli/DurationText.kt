package dev.cdb.cli

import dev.cdb.cli.text.quoted

internal const val MILLIS_PER_SECOND = 1_000L

internal object DurationText {
    const val METAVAR = "<duration>"
    const val CLI_FORMAT = "as 500ms, 30s or 2m"

    fun notADuration(text: String): String =
        "${quoted(text)} is not a duration. Write it $CLI_FORMAT; a bare number means seconds."

    fun tooLong(text: String): String = "${quoted(text)} is too long a duration to count in milliseconds."

    fun of(millis: Long): String {
        if (millis % MILLIS_PER_SECOND != 0L) return "${millis}ms"
        return "${millis / MILLIS_PER_SECOND}s"
    }
}
