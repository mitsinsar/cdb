package dev.cdb.cli

import dev.cdb.cli.text.quoted
import java.util.Locale

internal const val MILLIS_PER_SECOND = 1_000L
internal const val MILLIS_PER_MINUTE = 60_000L
private const val ELAPSED_FORMAT = "%.1fs"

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

    fun elapsed(millis: Long): String =
        String.format(Locale.ROOT, ELAPSED_FORMAT, millis.toDouble() / MILLIS_PER_SECOND)

    fun inLargestUnit(millis: Long): String {
        if (millis % MILLIS_PER_MINUTE == 0L) return "${millis / MILLIS_PER_MINUTE}m"
        return of(millis)
    }
}
