package dev.cdb.mcp

import dev.cdb.mcp.tools.DumpRequest
import dev.cdb.mcp.tools.KeyRequest
import dev.cdb.mcp.tools.KillRequest
import dev.cdb.mcp.tools.LaunchRequest
import dev.cdb.mcp.tools.ScreenshotRequest
import dev.cdb.mcp.tools.TapRequest
import dev.cdb.mcp.tools.TypeRequest
import dev.cdb.mcp.tools.WaitRequest
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.request.KeyPress

/**
 * What the cdb tools do. The MCP server validates each tool call's arguments, then calls one of these.
 */
interface CdbTools : ToolVocabulary {
    fun devices(): ToolAnswer

    fun launch(request: LaunchRequest): ToolAnswer

    fun kill(request: KillRequest): ToolAnswer

    fun dump(request: DumpRequest): ToolAnswer

    fun tap(request: TapRequest): ToolAnswer

    fun type(request: TypeRequest): ToolAnswer

    fun key(request: KeyRequest): ToolAnswer

    fun wait(request: WaitRequest): ToolAnswer

    fun screenshot(request: ScreenshotRequest): ToolAnswer
}

/**
 * The words the tools are described in, and how a key is named.
 *
 * [describe] must give a description for every parameter of the tool it is asked about, or building the
 * tool registry fails.
 */
interface ToolVocabulary {
    fun describe(tool: String): ToolTexts

    fun parseKeySpec(spec: String): KeySpecResult
}

data class ToolTexts(
    val description: String,
    val parameters: Map<String, String>,
)

sealed interface ToolAnswer {
    data class Succeeded(
        val text: String,
        val json: JsonValue,
        val image: String? = null,
    ) : ToolAnswer

    data class Failed(
        val message: String,
    ) : ToolAnswer
}

sealed interface KeySpecResult {
    data class Parsed(
        val keyPress: KeyPress,
    ) : KeySpecResult

    data class Invalid(
        val reason: String,
    ) : KeySpecResult
}
