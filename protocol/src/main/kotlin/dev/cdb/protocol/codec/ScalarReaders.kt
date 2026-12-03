package dev.cdb.protocol.codec

import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue

internal fun FieldReader.string(name: String): String = required(name, "a string", ::asText) ?: ""

internal fun FieldReader.optionalString(name: String): String? = optional(name, "a string", ::asText)

internal fun FieldReader.double(name: String): Double = required(name, "a number", ::asDouble) ?: 0.0

internal fun FieldReader.boolean(name: String): Boolean = required(name, "a boolean", ::asBoolean) ?: false

internal fun FieldReader.optionalBoolean(name: String): Boolean? = optional(name, "a boolean", ::asBoolean)

private fun asText(value: JsonValue): String? = (value as? JsonString)?.value

private fun asDouble(value: JsonValue): Double? = (value as? JsonNumber)?.value

private fun asBoolean(value: JsonValue): Boolean? = (value as? JsonBoolean)?.value

internal fun FieldReader.rejectEmpty(
    name: String,
    text: String,
) {
    if (text.isEmpty()) reject(name, "must not be empty")
}
