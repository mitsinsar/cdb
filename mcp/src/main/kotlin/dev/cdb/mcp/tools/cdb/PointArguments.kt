package dev.cdb.mcp.tools.cdb

import dev.cdb.mcp.json.jsonObject
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.request.TapTarget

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
