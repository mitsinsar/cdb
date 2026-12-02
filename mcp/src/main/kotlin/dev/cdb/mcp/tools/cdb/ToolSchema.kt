package dev.cdb.mcp.tools.cdb

import dev.cdb.mcp.json.jsonObject
import dev.cdb.mcp.json.toJson
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue

internal const val SCHEMA_TYPE = "type"
internal const val PROPERTIES = "properties"
internal const val REQUIRED = "required"
internal const val ADDITIONAL_PROPERTIES = "additionalProperties"
internal const val STRING_TYPE = "string"
internal const val INTEGER_TYPE = "integer"
internal const val NUMBER_TYPE = "number"
internal const val ARRAY_TYPE = "array"
internal const val ITEMS = "items"
internal const val MAX_ITEMS = "maxItems"
internal val OBJECT_TYPE: JsonValue = "object".toJson()
private const val DESCRIPTION = "description"

internal data class SchemaProperty(
    val name: String,
    val schema: JsonObject,
)

internal data class ToolSchema(
    val tool: String,
    val properties: List<SchemaProperty>,
    val required: List<String> = emptyList(),
)

internal fun ToolSchema.toJson(texts: ToolTexts): JsonObject =
    jsonObject(
        SCHEMA_TYPE to OBJECT_TYPE,
        PROPERTIES to JsonObject(properties.associate { property -> property.name to described(property, texts) }),
        REQUIRED to required.takeIf { names -> names.isNotEmpty() }?.let(::stringArray),
        ADDITIONAL_PROPERTIES to JsonBoolean(false),
    )

internal fun stringArray(values: List<String>): JsonArray = JsonArray(values.map { value -> value.toJson() })

internal fun typeOf(type: String): JsonObject = jsonObject(SCHEMA_TYPE to type.toJson())

private fun ToolSchema.described(
    property: SchemaProperty,
    texts: ToolTexts,
): JsonObject {
    val description = texts.parameters[property.name] ?: error("No description of \"${property.name}\" in $tool")
    return JsonObject(property.schema.fields + (DESCRIPTION to description.toJson()))
}
