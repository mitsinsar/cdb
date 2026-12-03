package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.json.jsonObject
import com.mitsinsar.cdb.mcp.json.toJson
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonValue

private const val AT_LEAST_ONE = 1.0

internal fun stringProperty(name: String): SchemaProperty = property(name, SCHEMA_TYPE to STRING_TYPE.toJson())

internal fun nonEmptyStringProperty(name: String): SchemaProperty =
    property(name, SCHEMA_TYPE to STRING_TYPE.toJson(), "minLength" to JsonNumber(AT_LEAST_ONE))

internal fun booleanProperty(name: String): SchemaProperty = property(name, SCHEMA_TYPE to "boolean".toJson())

internal fun integerProperty(
    name: String,
    minimum: Long,
): SchemaProperty = property(name, SCHEMA_TYPE to INTEGER_TYPE.toJson(), "minimum" to JsonNumber(minimum.toDouble()))

internal fun integerProperty(
    name: String,
    range: LongRange,
): SchemaProperty =
    property(
        name,
        SCHEMA_TYPE to INTEGER_TYPE.toJson(),
        "minimum" to JsonNumber(range.first.toDouble()),
        "maximum" to JsonNumber(range.last.toDouble()),
    )

internal fun stringArrayProperty(name: String): SchemaProperty =
    property(name, SCHEMA_TYPE to ARRAY_TYPE.toJson(), ITEMS to typeOf(STRING_TYPE))

internal fun nonEmptyStringArrayProperty(name: String): SchemaProperty =
    property(
        name,
        SCHEMA_TYPE to ARRAY_TYPE.toJson(),
        ITEMS to typeOf(STRING_TYPE),
        "minItems" to JsonNumber(AT_LEAST_ONE),
    )

internal fun stringMapProperty(name: String): SchemaProperty =
    property(name, SCHEMA_TYPE to OBJECT_TYPE, ADDITIONAL_PROPERTIES to typeOf(STRING_TYPE))

internal fun choiceProperty(
    name: String,
    values: List<String>,
): SchemaProperty = property(name, SCHEMA_TYPE to STRING_TYPE.toJson(), "enum" to stringArray(values))

private fun property(
    name: String,
    vararg fields: Pair<String, JsonValue>,
): SchemaProperty = SchemaProperty(name, jsonObject(*fields))
