package com.mitsinsar.cdb.cli.duration

import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.MILLIS_PER_MINUTE
import com.mitsinsar.cdb.cli.MILLIS_PER_SECOND

private val durationPattern = Regex("""(\d+)(ms|s|m)?""")
private val millisPerUnit = mapOf("ms" to 1L, "s" to MILLIS_PER_SECOND, "m" to MILLIS_PER_MINUTE)

internal sealed interface DurationParse {
    data class Parsed(
        val millis: Long,
    ) : DurationParse

    data class Invalid(
        val reason: String,
    ) : DurationParse
}

internal fun parseDuration(text: String): DurationParse {
    val match = durationPattern.matchEntire(text) ?: return DurationParse.Invalid(DurationText.notADuration(text))
    val (amountText, unit) = match.destructured
    val amount = amountText.toLongOrNull() ?: return DurationParse.Invalid(DurationText.tooLong(text))
    val unitMillis = millisPerUnit[unit] ?: MILLIS_PER_SECOND
    if (amount > Long.MAX_VALUE / unitMillis) return DurationParse.Invalid(DurationText.tooLong(text))
    return DurationParse.Parsed(amount * unitMillis)
}
