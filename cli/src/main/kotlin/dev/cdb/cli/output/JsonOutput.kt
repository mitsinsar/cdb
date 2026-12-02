package dev.cdb.cli.output

import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue

internal fun jsonObjectOf(vararg fields: Pair<String, JsonValue>): JsonObject = JsonObject(mapOf(*fields))

internal fun jsonNumber(value: Long): JsonValue = JsonNumber(value.toDouble())

internal fun jsonNumberOrNull(value: Long?): JsonValue = value?.let(::jsonNumber) ?: JsonNull

internal fun jsonTextOrNull(text: String?): JsonValue = text?.let(::JsonString) ?: JsonNull
