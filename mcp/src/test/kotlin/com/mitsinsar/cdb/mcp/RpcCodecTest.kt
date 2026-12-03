package com.mitsinsar.cdb.mcp

import com.mitsinsar.cdb.mcp.rpc.RpcCodec
import com.mitsinsar.cdb.mcp.rpc.RpcDecodeResult
import com.mitsinsar.cdb.mcp.rpc.RpcErrorCode
import com.mitsinsar.cdb.mcp.rpc.RpcId
import com.mitsinsar.cdb.mcp.rpc.RpcMessage
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RpcCodecTest {
    @Test
    fun `decodes a request with a number id`() {
        val decoded = RpcCodec.decode("""{"jsonrpc":"2.0","id":7,"method":"ping"}""")

        assertEquals(RpcDecodeResult.Decoded(RpcMessage.Request(RpcId.NumberId(7), "ping", null)), decoded)
    }

    @Test
    fun `decodes a request with a string id`() {
        val decoded = RpcCodec.decode("""{"jsonrpc":"2.0","id":"abc","method":"ping"}""")

        assertEquals(RpcDecodeResult.Decoded(RpcMessage.Request(RpcId.StringId("abc"), "ping", null)), decoded)
    }

    @Test
    fun `decodes a message without an id as a notification`() {
        val decoded = RpcCodec.decode("""{"jsonrpc":"2.0","method":"notifications/initialized"}""")

        assertEquals(RpcDecodeResult.Decoded(RpcMessage.Notification("notifications/initialized", null)), decoded)
    }

    @Test
    fun `answers a parse error for malformed json`() {
        val rejected = RpcCodec.decode("{not json") as RpcDecodeResult.Rejected

        assertEquals(RpcErrorCode.PARSE_ERROR.toDouble(), errorCode(rejected))
        assertEquals(JsonNull, rejected.response.fields["id"])
    }

    @Test
    fun `answers invalid request for a json array because batches are not supported`() {
        val rejected = RpcCodec.decode("""[{"jsonrpc":"2.0","id":1,"method":"ping"}]""") as RpcDecodeResult.Rejected

        assertEquals(RpcErrorCode.INVALID_REQUEST.toDouble(), errorCode(rejected))
    }

    @Test
    fun `answers invalid request when the method is missing`() {
        val rejected = RpcCodec.decode("""{"jsonrpc":"2.0","id":1}""") as RpcDecodeResult.Rejected

        assertEquals(RpcErrorCode.INVALID_REQUEST.toDouble(), errorCode(rejected))
    }

    @Test
    fun `answers invalid request when params is not an object`() {
        val rejected =
            RpcCodec.decode(
                """{"jsonrpc":"2.0","id":4,"method":"ping","params":[1]}""",
            ) as RpcDecodeResult.Rejected

        assertEquals(JsonNumber(4.0), rejected.response.fields["id"])
        assertEquals(RpcErrorCode.INVALID_REQUEST.toDouble(), errorCode(rejected))
    }

    @Test
    fun `answers invalid request when the id is a fraction`() {
        val rejected = RpcCodec.decode("""{"jsonrpc":"2.0","id":1.5,"method":"ping"}""") as RpcDecodeResult.Rejected

        assertEquals(RpcErrorCode.INVALID_REQUEST.toDouble(), errorCode(rejected))
    }

    @Test
    fun `keeps the params object of a request`() {
        val decoded =
            RpcCodec.decode(
                """{"id":1,"method":"tools/call","params":{"name":"echo"}}""",
            ) as RpcDecodeResult.Decoded

        val params = JsonObject(mapOf("name" to JsonString("echo")))
        assertEquals(params, decoded.message.params)
    }

    private fun errorCode(rejected: RpcDecodeResult.Rejected): Double {
        val error = rejected.response.fields["error"] as JsonObject
        return (error.fields["code"] as JsonNumber).value
    }
}
