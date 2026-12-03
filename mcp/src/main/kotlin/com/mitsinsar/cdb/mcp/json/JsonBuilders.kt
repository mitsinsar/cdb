package com.mitsinsar.cdb.mcp.json

import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue

fun jsonObject(vararg fields: Pair<String, JsonValue?>): JsonObject =
    JsonObject(fields.mapNotNull { (name, value) -> value?.let { present -> name to present } }.toMap())

fun String.toJson(): JsonValue = JsonString(this)

fun Long.toJson(): JsonValue = JsonNumber(toDouble())

val emptyJsonObject: JsonObject = JsonObject(emptyMap())
