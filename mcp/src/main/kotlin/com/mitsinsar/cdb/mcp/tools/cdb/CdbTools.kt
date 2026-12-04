package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.request.KeyPress

/**
 * What the cdb tools do. The MCP server checks each argument's JSON type, required arguments, minimums,
 * allowed values and key specs, then calls one of these.
 *
 * Implementations must check how the arguments combine (for example that exactly one of `text`, `tag` and
 * `at` is given) and answer [ToolAnswer.InvalidArguments] when they do not, naming the parameters.
 */
interface CdbTools :
    ToolVocabulary,
    GestureTools,
    CheckTools,
    ClipboardTools,
    LifecycleTools,
    WindowTools,
    DialogTools,
    MenuTools,
    RecordTools,
    HookTools {
    fun devices(): ToolAnswer

    fun launch(request: LaunchRequest): ToolAnswer

    fun attach(request: AttachRequest): ToolAnswer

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
        val images: List<String> = emptyList(),
    ) : ToolAnswer

    data class Failed(
        val message: String,
    ) : ToolAnswer

    data class InvalidArguments(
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
