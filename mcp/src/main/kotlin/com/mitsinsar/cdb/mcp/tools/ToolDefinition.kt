package com.mitsinsar.cdb.mcp.tools

import com.mitsinsar.cdb.protocol.json.JsonObject

data class ToolDefinition(
    val name: String,
    val description: String,
    val inputSchema: JsonObject,
    val call: (JsonObject) -> ToolOutcome,
)
