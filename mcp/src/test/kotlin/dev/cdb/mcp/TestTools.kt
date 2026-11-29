package dev.cdb.mcp

import dev.cdb.mcp.json.emptyJsonObject
import dev.cdb.mcp.json.jsonObject
import dev.cdb.mcp.json.toJson
import dev.cdb.mcp.tools.ToolContent
import dev.cdb.mcp.tools.ToolDefinition
import dev.cdb.mcp.tools.ToolOutcome
import dev.cdb.mcp.tools.ToolRegistry
import dev.cdb.protocol.json.JsonObject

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
