package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.quoted
import java.util.Locale

internal const val MILLIS_PER_SECOND = 1_000L
internal const val MILLIS_PER_MINUTE = 60_000L
private const val MILLIS_PER_HOUR = 3_600_000L
private const val ELAPSED_FORMAT = "%.1fs"
private const val HOUR_UNIT = "h"
private const val MINUTE_UNIT = "m"
private const val SECOND_UNIT = "s"
private const val UNIT_SEPARATOR = " "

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

    fun uptime(millis: Long): String {
        val parts =
            listOf(
                millis / MILLIS_PER_HOUR to HOUR_UNIT,
                millis % MILLIS_PER_HOUR / MILLIS_PER_MINUTE to MINUTE_UNIT,
                millis % MILLIS_PER_MINUTE / MILLIS_PER_SECOND to SECOND_UNIT,
            ).filter { (amount, _) -> amount > 0 }
        if (parts.isEmpty()) return "0$SECOND_UNIT"
        return parts.joinToString(UNIT_SEPARATOR) { (amount, unit) -> "$amount$unit" }
    }

    fun inLargestUnit(millis: Long): String {
        if (millis % MILLIS_PER_MINUTE == 0L) return "${millis / MILLIS_PER_MINUTE}m"
        return of(millis)
    }
}
