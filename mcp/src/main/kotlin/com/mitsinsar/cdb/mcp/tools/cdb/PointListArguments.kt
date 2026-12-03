package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.json.jsonObject
import com.mitsinsar.cdb.mcp.json.toJson
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.request.TapTarget

internal fun pointListProperty(
    name: String,
    maxItems: Int,
): SchemaProperty =
    SchemaProperty(
        name,
        jsonObject(
            SCHEMA_TYPE to ARRAY_TYPE.toJson(),
            ITEMS to pointSchema(),
            MAX_ITEMS to JsonNumber(maxItems.toDouble()),
        ),
    )

internal fun ToolArguments.points(name: String): List<TapTarget.At> =
    read(name, ArgumentText.AN_ARRAY_OF_POINTS, ::asPoints).orEmpty()

private fun asPoints(value: JsonValue): List<TapTarget.At>? {
    val items = (value as? JsonArray)?.items ?: return null
    val points = items.mapNotNull(::asPoint)
    return points.takeIf { points.size == items.size }
}
