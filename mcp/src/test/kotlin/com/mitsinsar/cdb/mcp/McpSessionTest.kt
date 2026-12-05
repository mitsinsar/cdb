package com.mitsinsar.cdb.mcp

import com.mitsinsar.cdb.mcp.json.jsonObject
import com.mitsinsar.cdb.mcp.json.toJson
import com.mitsinsar.cdb.mcp.rpc.RpcErrorCode
import com.mitsinsar.cdb.mcp.rpc.RpcId
import com.mitsinsar.cdb.mcp.rpc.RpcMessage
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class McpSessionTest {
    private val session = McpSession(testRegistry(), serverVersion = "9.9.9", instructions = TIPS)

    @Test
    fun `negotiates the protocol version`() {
        val result = resultOf(initialize(MCP_PROTOCOL_VERSION))

        assertEquals(JsonString(MCP_PROTOCOL_VERSION), result.fields["protocolVersion"])
    }

    @Test
    fun `sends usage tips as mcp instructions`() {
        val result = resultOf(initialize(MCP_PROTOCOL_VERSION))

        assertEquals(JsonString(TIPS), result.fields["instructions"])
    }

    @Test
    fun `answers its own version when the client asks for an unknown one`() {
        val result = resultOf(initialize("1999-01-01"))

        assertEquals(JsonString(MCP_PROTOCOL_VERSION), result.fields["protocolVersion"])
    }

    @Test
    fun `announces the tools capability and the server info`() {
        val result = resultOf(initialize(MCP_PROTOCOL_VERSION))

        val expectedInfo = jsonObject("name" to "cdb".toJson(), "version" to "9.9.9".toJson())
        assertEquals(expectedInfo, result.fields["serverInfo"])
        assertEquals(jsonObject("tools" to JsonObject(emptyMap())), result.fields["capabilities"])
    }

    @Test
    fun `answers ping with an empty object`() {
        val result = resultOf(session.handle(request("ping")))

        assertEquals(JsonObject(emptyMap()), result)
    }

    @Test
    fun `answers method not found`() {
        val response = session.handle(request("nope"))

        assertEquals(RpcErrorCode.METHOD_NOT_FOUND.toDouble(), errorCodeOf(response))
    }

    @Test
    fun `sends nothing for a notification`() {
        val response = session.handle(RpcMessage.Notification("notifications/initialized", null))

        assertNull(response)
    }

    @Test
    fun `lists registered tools`() {
        val result = resultOf(session.handle(request("tools/list")))

        val names = (result.fields["tools"] as JsonArray).items.map { tool -> (tool as JsonObject).fields["name"] }
        assertEquals(listOf(JsonString(ECHO_TOOL), JsonString(STRICT_TOOL), JsonString(BROKEN_TOOL)), names)
    }

    @Test
    fun `calls a tool and returns its content`() {
        val result = resultOf(session.handle(callTool(ECHO_TOOL)))

        val content = jsonObject("type" to "text".toJson(), "text" to "echoed 0".toJson())
        assertEquals(JsonArray(listOf(content)), result.fields["content"])
        assertEquals(JsonBoolean(false), result.fields["isError"])
    }

    @Test
    fun `turns invalid tool arguments into invalid params`() {
        val response = session.handle(callTool(STRICT_TOOL))

        assertEquals(RpcErrorCode.INVALID_PARAMS.toDouble(), errorCodeOf(response))
        assertEquals(INVALID_ARGUMENTS_MESSAGE, errorMessageOf(response))
    }

    @Test
    fun `names the tool when it is unknown`() {
        val response = session.handle(callTool("missing"))

        assertEquals(RpcErrorCode.INVALID_PARAMS.toDouble(), errorCodeOf(response))
        assertEquals("Unknown tool \"missing\"", errorMessageOf(response))
    }

    @Test
    fun `answers invalid params when the tool name is missing`() {
        val response = session.handle(request("tools/call", jsonObject()))

        assertEquals(RpcErrorCode.INVALID_PARAMS.toDouble(), errorCodeOf(response))
    }

    private fun initialize(version: String): JsonValue? =
        session.handle(request("initialize", jsonObject("protocolVersion" to version.toJson())))

    private fun callTool(name: String): RpcMessage = request("tools/call", jsonObject("name" to name.toJson()))

    private fun request(
        method: String,
        params: JsonObject? = null,
    ): RpcMessage = RpcMessage.Request(RpcId.NumberId(1), method, params)

    private fun resultOf(response: JsonValue?): JsonObject = (response as JsonObject).fields["result"] as JsonObject

    private fun errorOf(response: JsonValue?): JsonObject = (response as JsonObject).fields["error"] as JsonObject

    private fun errorCodeOf(response: JsonValue?): Double = (errorOf(response).fields["code"] as JsonNumber).value

    private fun errorMessageOf(response: JsonValue?): String = (errorOf(response).fields["message"] as JsonString).value

    private companion object {
        const val TIPS = "Read with dump --compact."
    }
}
