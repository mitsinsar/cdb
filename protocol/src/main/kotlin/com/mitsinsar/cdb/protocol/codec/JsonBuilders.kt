package com.mitsinsar.cdb.protocol.codec

import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue

internal fun jsonObject(vararg fields: Pair<String, JsonValue?>): JsonObject =
    JsonObject(fields.mapNotNull { (name, value) -> value?.let { present -> name to present } }.toMap())

internal fun String.toJson(): JsonValue = JsonString(this)

internal fun List<String>.toJsonStrings(): JsonValue = map { text -> text.toJson() }.toJsonArray()

internal fun Int.toJson(): JsonValue = JsonNumber(toDouble())

internal fun Long.toJson(): JsonValue = JsonNumber(toDouble())

internal fun Double.toJson(): JsonValue = JsonNumber(this)

internal fun Boolean.toJson(): JsonValue = JsonBoolean(this)

internal fun List<JsonValue>.toJsonArray(): JsonValue = JsonArray(this)
