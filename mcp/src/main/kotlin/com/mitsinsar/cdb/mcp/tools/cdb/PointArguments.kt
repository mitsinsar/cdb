package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.json.jsonObject
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.request.TapTarget

internal fun pointProperty(name: String): SchemaProperty = SchemaProperty(name, pointSchema())

internal fun pointSchema(): JsonObject =
    jsonObject(
        SCHEMA_TYPE to OBJECT_TYPE,
        PROPERTIES to jsonObject(ParameterName.X to typeOf(NUMBER_TYPE), ParameterName.Y to typeOf(NUMBER_TYPE)),
        REQUIRED to stringArray(listOf(ParameterName.X, ParameterName.Y)),
        ADDITIONAL_PROPERTIES to JsonBoolean(false),
    )

internal fun ToolArguments.point(name: String): TapTarget.At? = read(name, ArgumentText.A_POINT, ::asPoint)

internal fun asPoint(value: JsonValue): TapTarget.At? {
    val fields = (value as? JsonObject)?.fields ?: return null
    val horizontal = (fields[ParameterName.X] as? JsonNumber)?.value ?: return null
    val vertical = (fields[ParameterName.Y] as? JsonNumber)?.value ?: return null
    return TapTarget.At(horizontal, vertical)
}
