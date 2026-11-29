package dev.cdb.mcp.tools

import dev.cdb.protocol.json.JsonObject

data class ToolDefinition(
    val name: String,
    val description: String,
    val inputSchema: JsonObject,
    val call: (JsonObject) -> ToolOutcome,
)
