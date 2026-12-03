package com.mitsinsar.cdb.cli.output

import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue

internal fun jsonObjectOf(vararg fields: Pair<String, JsonValue>): JsonObject = JsonObject(mapOf(*fields))

internal fun jsonNumber(value: Long): JsonValue = JsonNumber(value.toDouble())

internal fun jsonNumberOrNull(value: Long?): JsonValue = value?.let(::jsonNumber) ?: JsonNull

internal fun jsonTextOrNull(text: String?): JsonValue = text?.let(::JsonString) ?: JsonNull
