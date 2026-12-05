package com.mitsinsar.cdb.mcp

import com.mitsinsar.cdb.mcp.json.emptyJsonObject
import com.mitsinsar.cdb.mcp.json.jsonObject
import com.mitsinsar.cdb.mcp.json.toJson
import com.mitsinsar.cdb.mcp.rpc.RpcErrorCode
import com.mitsinsar.cdb.mcp.rpc.RpcId
import com.mitsinsar.cdb.mcp.rpc.RpcMessage
import com.mitsinsar.cdb.mcp.rpc.RpcResponse
import com.mitsinsar.cdb.mcp.tools.ToolOutcome
import com.mitsinsar.cdb.mcp.tools.ToolRegistry
import com.mitsinsar.cdb.mcp.tools.toCallJson
import com.mitsinsar.cdb.mcp.tools.toListedJson
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue

const val MCP_PROTOCOL_VERSION = "2025-06-18"
private const val SERVER_NAME = "cdb"

class McpSession(
    private val tools: ToolRegistry,
    private val serverVersion: String,
    private val instructions: String,
) {
    fun handle(message: RpcMessage): JsonValue? =
        when (message) {
            is RpcMessage.Notification -> null
            is RpcMessage.Request -> answer(message)
        }

    private fun answer(request: RpcMessage.Request): JsonValue =
        when (request.method) {
            "initialize" -> RpcResponse.result(request.id, initializeResult(request.params))
            "ping" -> RpcResponse.result(request.id, emptyJsonObject)
            "tools/list" -> RpcResponse.result(request.id, listTools())
            "tools/call" -> callTool(request)
            else -> RpcResponse.error(request.id, RpcErrorCode.METHOD_NOT_FOUND, "Unknown method \"${request.method}\"")
        }

    private fun initializeResult(params: JsonObject?): JsonObject =
        jsonObject(
            "protocolVersion" to negotiatedVersion(params).toJson(),
            "capabilities" to jsonObject("tools" to emptyJsonObject),
            "serverInfo" to jsonObject("name" to SERVER_NAME.toJson(), "version" to serverVersion.toJson()),
            "instructions" to instructions.toJson(),
        )

    private fun negotiatedVersion(params: JsonObject?): String {
        val requested = (params?.fields?.get("protocolVersion") as? JsonString)?.value
        return if (requested == MCP_PROTOCOL_VERSION) requested else MCP_PROTOCOL_VERSION
    }

    private fun listTools(): JsonObject =
        jsonObject("tools" to JsonArray(tools.definitions.map { tool -> tool.toListedJson() }))

    private fun callTool(request: RpcMessage.Request): JsonValue {
        val name = (request.params?.fields?.get("name") as? JsonString)?.value
        if (name == null) return invalidParams(request.id, "tools/call needs a string \"name\"")
        val arguments =
            readArguments(request.params) ?: return invalidParams(request.id, "\"arguments\" must be an object")
        val tool = tools.find(name) ?: return invalidParams(request.id, "Unknown tool \"$name\"")
        return when (val outcome = tool.call(arguments)) {
            is ToolOutcome.Result -> RpcResponse.result(request.id, outcome.toCallJson())
            is ToolOutcome.InvalidArguments -> invalidParams(request.id, outcome.message)
        }
    }

    private fun readArguments(params: JsonObject): JsonObject? =
        when (val raw = params.fields["arguments"]) {
            null, JsonNull -> emptyJsonObject
            is JsonObject -> raw
            else -> null
        }

    private fun invalidParams(
        id: RpcId,
        message: String,
    ): JsonValue = RpcResponse.error(id, RpcErrorCode.INVALID_PARAMS, message)
}
