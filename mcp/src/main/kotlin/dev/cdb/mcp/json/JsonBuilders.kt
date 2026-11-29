package dev.cdb.mcp.json

import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue

fun jsonObject(vararg fields: Pair<String, JsonValue?>): JsonObject =
    JsonObject(fields.mapNotNull { (name, value) -> value?.let { present -> name to present } }.toMap())

fun String.toJson(): JsonValue = JsonString(this)

fun Long.toJson(): JsonValue = JsonNumber(toDouble())

val emptyJsonObject: JsonObject = JsonObject(emptyMap())
