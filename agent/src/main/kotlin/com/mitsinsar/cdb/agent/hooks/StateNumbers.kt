package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import java.math.BigDecimal
import java.math.BigInteger

private const val DOUBLE_MANTISSA_BITS = 53

// The largest integer a JSON number (a double) holds exactly; protocol's own constant is internal to it.
private val MAX_EXACT_INTEGER: BigInteger = BigInteger.TWO.pow(DOUBLE_MANTISSA_BITS)

internal fun numberJsonOf(number: Number): JsonValue =
    when (number) {
        is Byte, is Short, is Int, is Long -> integerJsonOf(BigInteger.valueOf(number.toLong()))
        is BigInteger -> integerJsonOf(number)
        is Float -> decimalJsonOf(number.toString().toDouble())
        is Double -> decimalJsonOf(number)
        is BigDecimal -> decimalJsonOf(number.toDouble())
        else -> JsonString(number.toString())
    }

private fun integerJsonOf(integer: BigInteger): JsonValue {
    if (integer.abs() > MAX_EXACT_INTEGER) return JsonString(integer.toString())
    return JsonNumber(integer.toDouble())
}

// JsonWriter writes a non-finite double as null, so NaN and the infinities go as their names.
private fun decimalJsonOf(decimal: Double): JsonValue {
    if (!decimal.isFinite()) return JsonString(decimal.toString())
    return JsonNumber(decimal)
}
