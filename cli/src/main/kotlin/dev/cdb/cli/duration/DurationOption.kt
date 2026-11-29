package dev.cdb.cli.duration

import com.github.ajalt.clikt.core.ParameterHolder
import com.github.ajalt.clikt.parameters.options.OptionWithValues
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import dev.cdb.cli.DurationText

internal fun ParameterHolder.durationOption(
    name: String,
    help: String,
    defaultMillis: Long,
): OptionWithValues<Long, Long, Long> =
    option(name, help = help, metavar = DurationText.METAVAR)
        .convert { text ->
            when (val duration = parseDuration(text)) {
                is DurationParse.Parsed -> duration.millis
                is DurationParse.Invalid -> fail(duration.reason)
            }
        }.default(defaultMillis)
