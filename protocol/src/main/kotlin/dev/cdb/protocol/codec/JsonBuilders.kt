package dev.cdb.protocol.codec

import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue

internal fun jsonObject(vararg fields: Pair<String, JsonValue?>): JsonObject =
    JsonObject(fields.mapNotNull { (name, value) -> value?.let { present -> name to present } }.toMap())

internal fun String.toJson(): JsonValue = JsonString(this)

internal fun Int.toJson(): JsonValue = JsonNumber(toDouble())

internal fun Long.toJson(): JsonValue = JsonNumber(toDouble())

internal fun Double.toJson(): JsonValue = JsonNumber(this)

internal fun Boolean.toJson(): JsonValue = JsonBoolean(this)

internal fun List<JsonValue>.toJsonArray(): JsonValue = JsonArray(this)
