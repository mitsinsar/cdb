package com.mitsinsar.cdb.mcp

import com.mitsinsar.cdb.mcp.rpc.RpcErrorCode
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.json.parseJson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.io.StringReader
import java.io.StringWriter

class McpServerTest {
    private val output = StringWriter()
    private val diagnosticsBytes = ByteArrayOutputStream()

    @Test
    fun `answers a parse error for malformed json`() {
        val responses = serve("{oops")

        assertEquals(RpcErrorCode.PARSE_ERROR.toDouble(), errorCode(responses.single()))
    }

    @Test
    fun `answers method not found`() {
        val responses = serve("""{"jsonrpc":"2.0","id":1,"method":"nope"}""")

        assertEquals(RpcErrorCode.METHOD_NOT_FOUND.toDouble(), errorCode(responses.single()))
    }

    @Test
    fun `sends nothing for a notification`() {
        serve("""{"jsonrpc":"2.0","method":"notifications/initialized"}""")

        assertEquals("", output.toString())
    }

    @Test
    fun `echoes a string id with its type`() {
        val responses = serve("""{"jsonrpc":"2.0","id":"req-1","method":"ping"}""")

        assertEquals(JsonString("req-1"), responses.single().fields["id"])
    }

    @Test
    fun `echoes a number id with its type`() {
        val responses = serve("""{"jsonrpc":"2.0","id":12,"method":"ping"}""")

        assertEquals(JsonNumber(12.0), responses.single().fields["id"])
    }

    @Test
    fun `answers requests in order`() {
        val responses =
            serve(
                """{"jsonrpc":"2.0","id":1,"method":"ping"}""",
                """{"jsonrpc":"2.0","id":2,"method":"nope"}""",
                """{"jsonrpc":"2.0","id":3,"method":"ping"}""",
            )

        assertEquals(listOf(1.0, 2.0, 3.0), responses.map { response -> (response.fields["id"] as JsonNumber).value })
    }

    @Test
    fun `answers a batch with invalid request`() {
        val responses = serve("""[{"jsonrpc":"2.0","id":1,"method":"ping"}]""")

        assertEquals(RpcErrorCode.INVALID_REQUEST.toDouble(), errorCode(responses.single()))
    }

    @Test
    fun `writes one line per response`() {
        serve("""{"id":1,"method":"ping"}""", "", """{"id":2,"method":"ping"}""")

        assertEquals(
            2,
            output
                .toString()
                .trimEnd('\n')
                .split('\n')
                .size,
        )
    }

    @Test
    fun `answers internal error and keeps serving when a tool throws`() {
        val responses =
            serve(
                """{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"$BROKEN_TOOL"}}""",
                """{"jsonrpc":"2.0","id":2,"method":"ping"}""",
            )

        assertEquals(RpcErrorCode.INTERNAL_ERROR.toDouble(), errorCode(responses[0]))
        assertEquals(JsonNumber(2.0), responses[1].fields["id"])
    }

    @Test
    fun `keeps stack traces out of the output stream when a tool throws`() {
        serve("""{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"$BROKEN_TOOL"}}""")

        assertFalse(output.toString().contains("at com.mitsinsar.cdb"))
        assertTrue(diagnosticsBytes.toString().contains("IllegalStateException"))
    }

    @Test
    fun `stops at end of input`() {
        val responses = serve()

        assertTrue(responses.isEmpty())
    }

    private fun serve(vararg lines: String): List<JsonObject> {
        val session = McpSession(testRegistry(), serverVersion = "1.0.0", instructions = "")
        val input = StringReader(lines.joinToString("\n")).buffered()
        McpServer(session, McpStreams(input, output, PrintStream(diagnosticsBytes, true, Charsets.UTF_8))).run()
        return output
            .toString()
            .lines()
            .filter { line -> line.isNotBlank() }
            .map(::parseObject)
    }

    private fun parseObject(line: String): JsonObject = (parseJson(line) as JsonParseResult.Parsed).value as JsonObject

    private fun errorCode(response: JsonObject): Double {
        val error: JsonValue? = response.fields["error"]
        return ((error as JsonObject).fields["code"] as JsonNumber).value
    }
}
