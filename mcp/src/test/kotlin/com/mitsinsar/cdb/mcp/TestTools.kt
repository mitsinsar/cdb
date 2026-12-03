package com.mitsinsar.cdb.mcp

import com.mitsinsar.cdb.mcp.json.emptyJsonObject
import com.mitsinsar.cdb.mcp.json.jsonObject
import com.mitsinsar.cdb.mcp.json.toJson
import com.mitsinsar.cdb.mcp.tools.ToolContent
import com.mitsinsar.cdb.mcp.tools.ToolDefinition
import com.mitsinsar.cdb.mcp.tools.ToolOutcome
import com.mitsinsar.cdb.mcp.tools.ToolRegistry
import com.mitsinsar.cdb.protocol.json.JsonObject

const val ECHO_TOOL = "echo"
const val STRICT_TOOL = "strict"
const val BROKEN_TOOL = "broken"
const val INVALID_ARGUMENTS_MESSAGE = "text must be a string"

private fun definition(
    name: String,
    call: (JsonObject) -> ToolOutcome,
): ToolDefinition =
    ToolDefinition(
        name = name,
        description = "The $name tool",
        inputSchema = jsonObject("type" to "object".toJson(), "properties" to emptyJsonObject),
        call = call,
    )

fun testRegistry(): ToolRegistry =
    ToolRegistry(
        listOf(
            definition(ECHO_TOOL) { arguments ->
                ToolOutcome.Result(
                    listOf(ToolContent.Text("echoed ${arguments.fields.size}")),
                    structured = null,
                    isError = false,
                )
            },
            definition(STRICT_TOOL) { _ -> ToolOutcome.InvalidArguments(INVALID_ARGUMENTS_MESSAGE) },
            definition(BROKEN_TOOL) { _ -> error("boom") },
        ),
    )
