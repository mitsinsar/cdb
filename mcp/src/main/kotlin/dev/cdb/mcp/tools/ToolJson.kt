package dev.cdb.mcp.tools

import dev.cdb.mcp.json.jsonObject
import dev.cdb.mcp.json.toJson
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue

private const val PNG_MIME_TYPE = "image/png"

fun ToolDefinition.toListedJson(): JsonObject =
    jsonObject("name" to name.toJson(), "description" to description.toJson(), "inputSchema" to inputSchema)

fun ToolOutcome.Result.toCallJson(): JsonObject =
    jsonObject(
        "content" to JsonArray(content.map(::contentJson)),
        "structuredContent" to structured,
        "isError" to JsonBoolean(isError),
    )

private fun contentJson(content: ToolContent): JsonValue =
    when (content) {
        is ToolContent.Text -> {
            jsonObject("type" to "text".toJson(), "text" to content.text.toJson())
        }

        is ToolContent.Image -> {
            jsonObject(
                "type" to "image".toJson(),
                "data" to content.base64Png.toJson(),
                "mimeType" to PNG_MIME_TYPE.toJson(),
            )
        }
    }
