package dev.cdb.protocol.codec

import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonValue
import kotlin.math.abs
import kotlin.math.floor

private const val MAX_EXACT_INTEGER = 9.007199254740992E15
private const val INTEGER_DESCRIPTION = "an integer"

internal fun FieldReader.long(name: String): Long = required(name, INTEGER_DESCRIPTION, ::asLong) ?: 0L

internal fun FieldReader.int(name: String): Int = required(name, INTEGER_DESCRIPTION, ::asInt) ?: 0

internal fun FieldReader.optionalInt(name: String): Int? = optional(name, INTEGER_DESCRIPTION, ::asInt)

private fun asLong(value: JsonValue): Long? {
    val number = (value as? JsonNumber)?.value ?: return null
    val isWhole = number == floor(number) && abs(number) <= MAX_EXACT_INTEGER
    return if (isWhole) number.toLong() else null
}

private fun asInt(value: JsonValue): Int? {
    val number = asLong(value) ?: return null
    return if (number in Int.MIN_VALUE..Int.MAX_VALUE) number.toInt() else null
}
