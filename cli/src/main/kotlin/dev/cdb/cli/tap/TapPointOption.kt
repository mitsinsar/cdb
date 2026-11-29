package dev.cdb.cli.tap

import com.github.ajalt.clikt.core.ParameterHolder
import com.github.ajalt.clikt.parameters.options.NullableOption
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.option
import dev.cdb.cli.TapText
import dev.cdb.protocol.request.TapTarget

private const val COORDINATE_SEPARATOR = ","
private const val COORDINATE_COUNT = 2

internal fun ParameterHolder.tapPointOption(): NullableOption<TapTarget.At, TapTarget.At> =
    option(TAP_FLAGS.at, help = TapText.AT_OPTION_HELP).convert { text ->
        parseTapPoint(text) ?: fail(TapText.malformedPoint(text))
    }

internal fun parseTapPoint(text: String): TapTarget.At? {
    val parts = text.split(COORDINATE_SEPARATOR)
    if (parts.size != COORDINATE_COUNT) return null
    val (xText, yText) = parts
    val x = coordinateOf(xText) ?: return null
    val y = coordinateOf(yText) ?: return null
    return TapTarget.At(x, y)
}

private fun coordinateOf(text: String): Double? = text.trim().toDoubleOrNull()?.takeIf { value -> value.isFinite() }
